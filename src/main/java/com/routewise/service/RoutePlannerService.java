package com.routewise.service;

import com.routewise.entity.RouteEntity;
import com.routewise.entity.RouteStopEntity;
import com.routewise.model.AlertStatus;
import com.routewise.model.ServiceAlert;
import com.routewise.model.Stop;
import com.routewise.model.TripLeg;
import com.routewise.model.TripPlan;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Plans fastest scheduled journeys across the RouteWise network using time-dependent
 * Dijkstra routing, factoring in bus departure timetables, waiting times, transfers,
 * live alerts, and alternative journey discovery.
 */
@Service
public class RoutePlannerService {

    static final int TRANSFER_PENALTY_MINUTES = 4;
    private static final int MAX_ALTERNATIVES = 3;

    private final TransitService transitService;
    private final AlertService alertService;
    private final ScheduleService scheduleService;

    public RoutePlannerService(
            TransitService transitService,
            AlertService alertService,
            ScheduleService scheduleService
    ) {
        this.transitService = transitService;
        this.alertService = alertService;
        this.scheduleService = scheduleService;
    }

    private record Edge(String nextStopId, RouteEntity route, String direction, int segmentMinutes) {
    }

    private record State(String stopId, String routeId, String direction) {
    }

    private record QueueEntry(State state, int arrivalMinutes) {
    }

    private record PathStep(
            State previousState,
            String fromStopId,
            String toStopId,
            RouteEntity route,
            String direction,
            int boardMinutes,
            int arrivalMinutes,
            int waitingMinutes,
            int rideMinutes,
            boolean scheduleVerified
    ) {
    }

    private record SearchResult(int finalArrivalMinutes, List<PathStep> steps) {
    }

    /**
     * Plans the fastest journey starting at the current local time.
     */
    public TripPlan planTrip(String fromStopId, String toStopId) {
        return planTrip(fromStopId, toStopId, LocalTime.now());
    }

    /**
     * Plans the fastest scheduled journey and up to 3 alternative journeys starting at requestedTime.
     */
    public TripPlan planTrip(String fromStopId, String toStopId, LocalTime requestedTime) {
        Stop origin = resolveStop(fromStopId);
        Stop destination = resolveStop(toStopId);
        LocalTime effectiveTime = requestedTime != null ? requestedTime : LocalTime.now();
        int requestedMinutes = ScheduleService.toMinutesOfDay(effectiveTime);
        String requestedFormatted = ScheduleService.formatMinutes(requestedMinutes);

        if (origin.id().equals(destination.id())) {
            return new TripPlan(
                    origin.id(), origin.name(),
                    destination.id(), destination.name(),
                    requestedFormatted, requestedFormatted, requestedFormatted,
                    0, 0, 0, 0, 0, 0,
                    List.of(), List.of(), List.of(),
                    "Origin and destination are the same stop."
            );
        }

        List<RouteEntity> allRoutes = transitService.getAllRouteEntities();
        Map<String, Stop> stopsById = transitService.getAllStops().stream()
                .collect(Collectors.toMap(Stop::id, Function.identity()));
        Map<String, ServiceAlert> alertsByRouteId = alertService.getAllAlerts().stream()
                .collect(Collectors.toMap(ServiceAlert::routeId, Function.identity()));

        TripPlan bestPlan = findPlan(
                origin, destination, requestedMinutes, requestedFormatted,
                allRoutes, stopsById, alertsByRouteId, Set.of()
        );
        if (bestPlan == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No active transit route found from " + origin.id() + " to " + destination.id()
            );
        }

        List<TripPlan> alternatives = findAlternatives(
                bestPlan, origin, destination, requestedMinutes, requestedFormatted,
                allRoutes, stopsById, alertsByRouteId
        );
        List<ServiceAlert> relevantAlerts = collectRelevantAlerts(
                origin.id(), destination.id(), bestPlan, alternatives, allRoutes, alertsByRouteId
        );

        return new TripPlan(
                bestPlan.fromStopId(),
                bestPlan.fromStopName(),
                bestPlan.toStopId(),
                bestPlan.toStopName(),
                bestPlan.requestedDepartureTime(),
                bestPlan.departureTime(),
                bestPlan.arrivalTime(),
                bestPlan.estimatedMinutes(),
                bestPlan.waitingMinutes(),
                bestPlan.rideMinutes(),
                bestPlan.transferMinutes(),
                bestPlan.totalHops(),
                bestPlan.transfers(),
                bestPlan.legs(),
                relevantAlerts,
                alternatives,
                bestPlan.scheduleNotice()
        );
    }

    private TripPlan findPlan(
            Stop origin,
            Stop destination,
            int requestedMinutes,
            String requestedFormatted,
            List<RouteEntity> allRoutes,
            Map<String, Stop> stopsById,
            Map<String, ServiceAlert> alertsByRouteId,
            Set<String> excludedRouteIds
    ) {
        Map<String, List<Edge>> graph = buildActiveGraph(allRoutes, alertsByRouteId, excludedRouteIds);
        SearchResult result = findFastestSteps(origin.id(), destination.id(), requestedMinutes, graph, alertsByRouteId);
        if (result == null) {
            return null;
        }

        List<TripLeg> legs = mergeStepsIntoLegs(result.steps(), stopsById, alertsByRouteId);
        int waitingMinutes = legs.stream().mapToInt(TripLeg::waitingMinutes).sum();
        int rideMinutes = legs.stream().mapToInt(TripLeg::rideMinutes).sum();
        int transfers = Math.max(0, legs.size() - 1);
        int transferMinutes = transfers * TRANSFER_PENALTY_MINUTES;
        int totalMinutes = result.finalArrivalMinutes() - requestedMinutes;

        boolean allSchedulesVerified = legs.stream().allMatch(TripLeg::scheduleVerified);
        boolean allRoutesVerified = legs.stream().allMatch(TripLeg::routeVerified);
        String scheduleNotice;
        if (allSchedulesVerified && allRoutesVerified) {
            scheduleNotice = "Verified route corridors and departure schedules.";
        } else {
            scheduleNotice = "Estimated departure schedules and segment travel times are used; official minute-by-minute TNSTC town bus timetables are not published online. Check each leg badge for CCMC vs directory corridor verification.";
        }

        return new TripPlan(
                origin.id(),
                origin.name(),
                destination.id(),
                destination.name(),
                requestedFormatted,
                legs.get(0).departureTime(),
                legs.get(legs.size() - 1).arrivalTime(),
                totalMinutes,
                waitingMinutes,
                rideMinutes,
                transferMinutes,
                result.steps().size(),
                transfers,
                legs,
                List.of(),
                List.of(),
                scheduleNotice
        );
    }

    private List<TripPlan> findAlternatives(
            TripPlan bestPlan,
            Stop origin,
            Stop destination,
            int requestedMinutes,
            String requestedFormatted,
            List<RouteEntity> allRoutes,
            Map<String, Stop> stopsById,
            Map<String, ServiceAlert> alertsByRouteId
    ) {
        Map<List<String>, TripPlan> uniqueAlternatives = new LinkedHashMap<>();
        List<String> bestSignature = routeSignature(bestPlan);

        for (TripLeg leg : bestPlan.legs()) {
            TripPlan candidate = findPlan(
                    origin, destination, requestedMinutes, requestedFormatted,
                    allRoutes, stopsById, alertsByRouteId, Set.of(leg.routeId())
            );
            if (candidate != null) {
                List<String> signature = routeSignature(candidate);
                if (!signature.equals(bestSignature)) {
                    uniqueAlternatives.putIfAbsent(signature, candidate);
                }
            }
        }

        return uniqueAlternatives.values().stream()
                .sorted(Comparator.comparingInt(TripPlan::estimatedMinutes))
                .limit(MAX_ALTERNATIVES)
                .toList();
    }

    private List<String> routeSignature(TripPlan plan) {
        return plan.legs().stream().map(TripLeg::routeId).toList();
    }

    private List<ServiceAlert> collectRelevantAlerts(
            String originId,
            String destinationId,
            TripPlan bestPlan,
            List<TripPlan> alternatives,
            List<RouteEntity> allRoutes,
            Map<String, ServiceAlert> alertsByRouteId
    ) {
        if (alertsByRouteId.isEmpty()) {
            return List.of();
        }
        Set<String> relevantRouteIds = new HashSet<>();
        bestPlan.legs().forEach(leg -> relevantRouteIds.add(leg.routeId()));
        alternatives.forEach(alt -> alt.legs().forEach(leg -> relevantRouteIds.add(leg.routeId())));

        for (RouteEntity route : allRoutes) {
            List<String> stopIds = route.getStopIds();
            if (stopIds.contains(originId) || stopIds.contains(destinationId)) {
                relevantRouteIds.add(route.getId());
            }
        }

        return alertsByRouteId.values().stream()
                .filter(alert -> relevantRouteIds.contains(alert.routeId()))
                .sorted(Comparator.comparing(ServiceAlert::routeId))
                .toList();
    }

    private Stop resolveStop(String stopId) {
        return transitService.findStopById(stopId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Stop not found: " + stopId
                ));
    }

    private Map<String, List<Edge>> buildActiveGraph(
            List<RouteEntity> allRoutes,
            Map<String, ServiceAlert> alertsByRouteId,
            Set<String> excludedRouteIds
    ) {
        Map<String, List<Edge>> graph = new HashMap<>();
        for (RouteEntity route : allRoutes) {
            if (excludedRouteIds.contains(route.getId()) || isUnavailable(alertsByRouteId.get(route.getId()))) {
                continue;
            }
            List<RouteStopEntity> stops = route.getStops();
            for (int i = 0; i < stops.size() - 1; i++) {
                String a = stops.get(i).getStop().getId();
                String b = stops.get(i + 1).getStop().getId();
                int segMin = stops.get(i + 1).getMinutesFromPrevious() > 0
                        ? stops.get(i + 1).getMinutesFromPrevious()
                        : route.getMinutesPerStop();
                graph.computeIfAbsent(a, k -> new ArrayList<>()).add(new Edge(b, route, "OUTBOUND", segMin));
                graph.computeIfAbsent(b, k -> new ArrayList<>()).add(new Edge(a, route, "RETURN", segMin));
            }
        }
        return graph;
    }

    private SearchResult findFastestSteps(
            String originId,
            String destinationId,
            int requestedMinutes,
            Map<String, List<Edge>> graph,
            Map<String, ServiceAlert> alertsByRouteId
    ) {
        PriorityQueue<QueueEntry> queue = new PriorityQueue<>(Comparator.comparingInt(QueueEntry::arrivalMinutes));
        Map<State, Integer> bestArrival = new HashMap<>();
        Map<State, PathStep> previousStep = new HashMap<>();

        State start = new State(originId, null, null);
        bestArrival.put(start, requestedMinutes);
        queue.add(new QueueEntry(start, requestedMinutes));

        while (!queue.isEmpty()) {
            QueueEntry current = queue.poll();
            State currentState = current.state();
            if (current.arrivalMinutes() > bestArrival.getOrDefault(currentState, Integer.MAX_VALUE)) {
                continue;
            }
            if (currentState.stopId().equals(destinationId)) {
                return new SearchResult(current.arrivalMinutes(), reconstructSteps(start, currentState, previousStep));
            }

            for (Edge edge : graph.getOrDefault(currentState.stopId(), List.of())) {
                RouteEntity route = edge.route();
                boolean sameBus = route.getId().equals(currentState.routeId())
                        && edge.direction().equals(currentState.direction());

                PathStep candidateStep;
                if (sameBus) {
                    int boardMin = current.arrivalMinutes();
                    int arrivalMin = boardMin + edge.segmentMinutes();
                    candidateStep = new PathStep(
                            currentState, currentState.stopId(), edge.nextStopId(),
                            route, edge.direction(), boardMin, arrivalMin,
                            0, edge.segmentMinutes(), route.isScheduleVerified()
                    );
                } else {
                    int transferBuffer = currentState.routeId() != null ? TRANSFER_PENALTY_MINUTES : 0;
                    int earliestBoard = current.arrivalMinutes() + transferBuffer;
                    int extraDelay = delayMinutes(alertsByRouteId.get(route.getId()));
                    ScheduleService.ScheduledSegment seg = scheduleService.findNextDeparture(
                            route, currentState.stopId(), edge.nextStopId(), earliestBoard, extraDelay
                    );
                    candidateStep = new PathStep(
                            currentState, currentState.stopId(), edge.nextStopId(),
                            route, edge.direction(), seg.boardMinutesOfDay(), seg.arrivalMinutesOfDay(),
                            seg.waitingMinutes(), seg.rideMinutes(), seg.scheduleVerified()
                    );
                }

                State nextState = new State(edge.nextStopId(), route.getId(), edge.direction());
                if (candidateStep.arrivalMinutes() < bestArrival.getOrDefault(nextState, Integer.MAX_VALUE)) {
                    bestArrival.put(nextState, candidateStep.arrivalMinutes());
                    previousStep.put(nextState, candidateStep);
                    queue.add(new QueueEntry(nextState, candidateStep.arrivalMinutes()));
                }
            }
        }

        return null;
    }

    private boolean isUnavailable(ServiceAlert alert) {
        return alert != null && (alert.status() == AlertStatus.SUSPENDED || alert.status() == AlertStatus.CANCELLED);
    }

    private int delayMinutes(ServiceAlert alert) {
        return alert != null ? alert.delayMinutes() : 0;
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

    private List<TripLeg> mergeStepsIntoLegs(
            List<PathStep> steps,
            Map<String, Stop> stopsById,
            Map<String, ServiceAlert> alertsByRouteId
    ) {
        List<TripLeg> legs = new ArrayList<>();
        List<PathStep> currentLegSteps = new ArrayList<>();
        currentLegSteps.add(steps.get(0));

        for (int i = 1; i < steps.size(); i++) {
            PathStep step = steps.get(i);
            PathStep prev = currentLegSteps.get(currentLegSteps.size() - 1);
            if (!step.route().getId().equals(prev.route().getId()) || !step.direction().equals(prev.direction())) {
                legs.add(createLeg(currentLegSteps, stopsById, alertsByRouteId));
                currentLegSteps = new ArrayList<>();
            }
            currentLegSteps.add(step);
        }
        legs.add(createLeg(currentLegSteps, stopsById, alertsByRouteId));
        return legs;
    }

    private TripLeg createLeg(
            List<PathStep> legSteps,
            Map<String, Stop> stopsById,
            Map<String, ServiceAlert> alertsByRouteId
    ) {
        PathStep first = legSteps.get(0);
        PathStep last = legSteps.get(legSteps.size() - 1);
        RouteEntity route = first.route();

        List<String> stopIds = new ArrayList<>();
        stopIds.add(first.fromStopId());
        for (PathStep step : legSteps) {
            stopIds.add(step.toStopId());
        }
        List<String> stopNames = stopIds.stream()
                .map(id -> stopsById.containsKey(id) ? stopsById.get(id).name() : id)
                .toList();

        int waitingMinutes = first.waitingMinutes();
        int rideMinutes = legSteps.stream().mapToInt(PathStep::rideMinutes).sum();
        ServiceAlert alert = alertsByRouteId.get(route.getId());

        return new TripLeg(
                route.getId(),
                route.getCode(),
                route.getName(),
                route.getMode(),
                first.direction(),
                first.fromStopId(),
                stopsById.get(first.fromStopId()).name(),
                last.toStopId(),
                stopsById.get(last.toStopId()).name(),
                ScheduleService.formatMinutes(first.boardMinutes()),
                ScheduleService.formatMinutes(last.arrivalMinutes()),
                waitingMinutes,
                rideMinutes,
                waitingMinutes + rideMinutes,
                delayMinutes(alert),
                route.isRouteVerified(),
                first.scheduleVerified(),
                alert != null ? alert.status().name() : null,
                alert != null ? alert.reason() : null,
                stopIds,
                stopNames
        );
    }
}
