package com.routewise.service;

import com.routewise.model.Route;
import com.routewise.model.Stop;
import com.routewise.model.TripLeg;
import com.routewise.model.TripPlan;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Plans shortest-hop journeys across the RouteWise transit network using Breadth-First Search.
 */
@Service
public class RoutePlannerService {

    private final TransitService transitService;

    public RoutePlannerService(TransitService transitService) {
        this.transitService = transitService;
    }

    private record Edge(String nextStopId, Route route) {
    }

    private record PathStep(String fromStopId, String toStopId, Route route) {
    }

    /**
     * Finds a shortest-hop trip plan between two stop IDs.
     */
    public TripPlan planTrip(String fromStopId, String toStopId) {
        Stop origin = resolveStop(fromStopId);
        Stop destination = resolveStop(toStopId);

        if (origin.id().equals(destination.id())) {
            return new TripPlan(
                    origin.id(), origin.name(),
                    destination.id(), destination.name(),
                    0, 0, List.of()
            );
        }

        Map<String, List<Edge>> graph = buildGraph();
        List<PathStep> steps = findShortestSteps(origin.id(), destination.id(), graph);
        if (steps.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No transit route found from " + origin.id() + " to " + destination.id()
            );
        }

        Map<String, Stop> stopsById = transitService.getAllStops().stream()
                .collect(Collectors.toMap(Stop::id, Function.identity()));
        List<TripLeg> legs = mergeStepsIntoLegs(steps, stopsById);

        return new TripPlan(
                origin.id(), origin.name(),
                destination.id(), destination.name(),
                steps.size(),
                Math.max(0, legs.size() - 1),
                legs
        );
    }

    private Stop resolveStop(String stopId) {
        return transitService.findStopById(stopId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Stop not found: " + stopId
                ));
    }

    private Map<String, List<Edge>> buildGraph() {
        Map<String, List<Edge>> graph = new HashMap<>();
        for (Route route : transitService.getAllRoutes()) {
            List<String> stopIds = route.stopIds();
            for (int i = 0; i < stopIds.size() - 1; i++) {
                String a = stopIds.get(i);
                String b = stopIds.get(i + 1);
                graph.computeIfAbsent(a, k -> new ArrayList<>()).add(new Edge(b, route));
                graph.computeIfAbsent(b, k -> new ArrayList<>()).add(new Edge(a, route));
            }
        }
        return graph;
    }

    private List<PathStep> findShortestSteps(
            String originId,
            String destinationId,
            Map<String, List<Edge>> graph
    ) {
        Queue<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        Map<String, PathStep> previousStep = new HashMap<>();

        queue.add(originId);
        visited.add(originId);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            if (current.equals(destinationId)) {
                return reconstructSteps(originId, destinationId, previousStep);
            }

            PathStep incoming = previousStep.get(current);
            String activeRouteId = incoming != null ? incoming.route().id() : null;

            for (Edge edge : orderedEdges(graph.getOrDefault(current, List.of()), activeRouteId)) {
                if (visited.add(edge.nextStopId())) {
                    previousStep.put(edge.nextStopId(), new PathStep(current, edge.nextStopId(), edge.route()));
                    queue.add(edge.nextStopId());
                }
            }
        }

        return List.of();
    }

    // Check edges on the current route first so equal-length paths avoid extra transfers.
    private List<Edge> orderedEdges(List<Edge> edges, String activeRouteId) {
        if (activeRouteId == null || edges.size() <= 1) {
            return edges;
        }
        List<Edge> sameRoute = new ArrayList<>();
        List<Edge> otherRoutes = new ArrayList<>();
        for (Edge edge : edges) {
            if (edge.route().id().equals(activeRouteId)) {
                sameRoute.add(edge);
            } else {
                otherRoutes.add(edge);
            }
        }
        sameRoute.addAll(otherRoutes);
        return sameRoute;
    }

    private List<PathStep> reconstructSteps(
            String originId,
            String destinationId,
            Map<String, PathStep> previousStep
    ) {
        List<PathStep> steps = new ArrayList<>();
        String cursor = destinationId;
        while (!cursor.equals(originId)) {
            PathStep step = previousStep.get(cursor);
            steps.add(step);
            cursor = step.fromStopId();
        }
        Collections.reverse(steps);
        return steps;
    }

    private List<TripLeg> mergeStepsIntoLegs(List<PathStep> steps, Map<String, Stop> stopsById) {
        List<TripLeg> legs = new ArrayList<>();
        Route currentRoute = steps.get(0).route();
        List<String> currentStops = new ArrayList<>();
        currentStops.add(steps.get(0).fromStopId());

        for (PathStep step : steps) {
            if (!step.route().id().equals(currentRoute.id())) {
                legs.add(createLeg(currentRoute, currentStops, stopsById));
                currentRoute = step.route();
                currentStops = new ArrayList<>();
                currentStops.add(step.fromStopId());
            }
            currentStops.add(step.toStopId());
        }
        legs.add(createLeg(currentRoute, currentStops, stopsById));
        return legs;
    }

    private TripLeg createLeg(Route route, List<String> stopIds, Map<String, Stop> stopsById) {
        String firstId = stopIds.get(0);
        String lastId = stopIds.get(stopIds.size() - 1);
        return new TripLeg(
                route.id(),
                route.code(),
                route.name(),
                route.mode(),
                firstId,
                stopsById.get(firstId).name(),
                lastId,
                stopsById.get(lastId).name(),
                stopIds
        );
    }
}
