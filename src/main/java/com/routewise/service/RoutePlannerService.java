package com.routewise.service;

import com.routewise.model.AlertStatus;
import com.routewise.model.Route;
import com.routewise.model.ServiceAlert;
import com.routewise.model.Stop;
import com.routewise.model.TripLeg;
import com.routewise.model.TripPlan;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Plans fastest-time journeys across the RouteWise transit network using Dijkstra's algorithm,
 * factoring in live route delays, suspensions, and transfer time.
 */
@Service
public class RoutePlannerService {

    static final int TRANSFER_PENALTY_MINUTES = 4;

    private final TransitService transitService;
    private final AlertService alertService;

    public RoutePlannerService(TransitService transitService, AlertService alertService) {
        this.transitService = transitService;
        this.alertService = alertService;
    }

    private record Edge(String nextStopId, Route route) {
    }

    private record State(String stopId, String routeId) {
    }

    private record QueueEntry(State state, int minutes) {
    }

    private record PathStep(State previousState, String fromStopId, String toStopId, Route route) {
    }

    private record SearchResult(int totalMinutes, List<PathStep> steps) {
    }

    /**
     * Finds the fastest trip plan between two stop IDs based on current travel times and live alerts.
     */
    public TripPlan planTrip(String fromStopId, String toStopId) {
        Stop origin = resolveStop(fromStopId);
        Stop destination = resolveStop(toStopId);

        if (origin.id().equals(destination.id())) {
            return new TripPlan(
                    origin.id(), origin.name(),
                    destination.id(), destination.name(),
                    0, 0, 0, List.of()
            );
        }

        Map<String, List<Edge>> graph = buildActiveGraph();
        SearchResult result = findFastestSteps(origin.id(), destination.id(), graph);
        if (result == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No transit route found from " + origin.id() + " to " + destination.id()
            );
        }

        Map<String, Stop> stopsById = transitService.getAllStops().stream()
                .collect(Collectors.toMap(Stop::id, Function.identity()));
        List<TripLeg> legs = mergeStepsIntoLegs(result.steps(), stopsById);

        return new TripPlan(
                origin.id(), origin.name(),
                destination.id(), destination.name(),
                result.totalMinutes(),
                result.steps().size(),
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

    private Map<String, List<Edge>> buildActiveGraph() {
        Map<String, List<Edge>> graph = new HashMap<>();
        for (Route route : transitService.getAllRoutes()) {
            if (isSuspended(route.id())) {
                continue;
            }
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

    private SearchResult findFastestSteps(
            String originId,
            String destinationId,
            Map<String, List<Edge>> graph
    ) {
        PriorityQueue<QueueEntry> queue = new PriorityQueue<>(Comparator.comparingInt(QueueEntry::minutes));
        Map<State, Integer> bestMinutes = new HashMap<>();
        Map<State, PathStep> previousStep = new HashMap<>();

        State start = new State(originId, null);
        bestMinutes.put(start, 0);
        queue.add(new QueueEntry(start, 0));

        while (!queue.isEmpty()) {
            QueueEntry current = queue.poll();
            State currentState = current.state();
            if (current.minutes() > bestMinutes.getOrDefault(currentState, Integer.MAX_VALUE)) {
                continue;
            }
            if (currentState.stopId().equals(destinationId)) {
                return new SearchResult(current.minutes(), reconstructSteps(start, currentState, previousStep));
            }

            for (Edge edge : graph.getOrDefault(currentState.stopId(), List.of())) {
                Route route = edge.route();
                boolean isNewBoarding = !route.id().equals(currentState.routeId());
                int transferPenalty = (currentState.routeId() != null && isNewBoarding)
                        ? TRANSFER_PENALTY_MINUTES
                        : 0;
                int boardingDelay = isNewBoarding ? delayMinutesForRoute(route.id()) : 0;
                int nextMinutes = current.minutes() + route.minutesPerStop() + transferPenalty + boardingDelay;

                State nextState = new State(edge.nextStopId(), route.id());
                if (nextMinutes < bestMinutes.getOrDefault(nextState, Integer.MAX_VALUE)) {
                    bestMinutes.put(nextState, nextMinutes);
                    previousStep.put(nextState, new PathStep(currentState, currentState.stopId(), edge.nextStopId(), route));
                    queue.add(new QueueEntry(nextState, nextMinutes));
                }
            }
        }

        return null;
    }

    private boolean isSuspended(String routeId) {
        return alertService.findAlertForRoute(routeId)
                .map(alert -> alert.status() == AlertStatus.SUSPENDED)
                .orElse(false);
    }

    private int delayMinutesForRoute(String routeId) {
        return alertService.findAlertForRoute(routeId)
                .map(ServiceAlert::delayMinutes)
                .orElse(0);
    }

    private List<PathStep> reconstructSteps(
            State start,
            State target,
            Map<State, PathStep> previousStep
    ) {
        List<PathStep> steps = new ArrayList<>();
        State cursor = target;
        while (!cursor.equals(start)) {
            PathStep step = previousStep.get(cursor);
            steps.add(step);
            cursor = step.previousState();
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
        int hops = stopIds.size() - 1;
        int delay = delayMinutesForRoute(route.id());
        int estimatedMinutes = (hops * route.minutesPerStop()) + delay;
        return new TripLeg(
                route.id(),
                route.code(),
                route.name(),
                route.mode(),
                firstId,
                stopsById.get(firstId).name(),
                lastId,
                stopsById.get(lastId).name(),
                estimatedMinutes,
                delay,
                stopIds
        );
    }
}
