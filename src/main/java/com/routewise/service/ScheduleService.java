package com.routewise.service;

import com.routewise.entity.RouteDepartureEntity;
import com.routewise.entity.RouteEntity;
import com.routewise.entity.RouteStopEntity;
import com.routewise.model.RouteDeparture;
import com.routewise.repository.RouteDepartureRepository;
import com.routewise.repository.RouteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.util.List;
import java.util.Locale;

/**
 * Manages bus departure schedules and calculates waiting and arrival times.
 */
@Service
public class ScheduleService {

    private static final int MINUTES_PER_DAY = 24 * 60;

    private final RouteRepository routeRepository;
    private final RouteDepartureRepository departureRepository;

    public ScheduleService(RouteRepository routeRepository, RouteDepartureRepository departureRepository) {
        this.routeRepository = routeRepository;
        this.departureRepository = departureRepository;
    }

    /**
     * Computed departure and arrival timing for riding a route segment.
     */
    public record ScheduledSegment(
            String direction,
            int boardMinutesOfDay,
            int arrivalMinutesOfDay,
            int waitingMinutes,
            int rideMinutes,
            boolean scheduleVerified
    ) {
        public String formattedDeparture() {
            return formatMinutes(boardMinutesOfDay);
        }

        public String formattedArrival() {
            return formatMinutes(arrivalMinutesOfDay);
        }
    }

    /**
     * Returns all departures for a route ordered by direction and time.
     */
    public List<RouteDeparture> getDeparturesForRoute(String routeId) {
        String normalizedId = normalizeId(routeId);
        if (!routeRepository.existsById(normalizedId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Route not found: " + routeId);
        }
        return departureRepository.findByRouteIdOrderByDirectionAscDepartureTimeAsc(normalizedId).stream()
                .map(RouteDepartureEntity::toModel)
                .toList();
    }

    /**
     * Adds a scheduled departure time to a route in OUTBOUND or RETURN direction.
     */
    public RouteDeparture addDeparture(String routeId, String direction, LocalTime departureTime, boolean verified) {
        String normalizedId = normalizeId(routeId);
        RouteEntity route = routeRepository.findById(normalizedId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Route not found: " + routeId));

        String normalizedDir = normalizeDirection(direction);
        RouteDepartureEntity saved = departureRepository.save(
                new RouteDepartureEntity(route, normalizedDir, departureTime, verified)
        );
        return saved.toModel();
    }

    /**
     * Computes the next available departure, waiting time, and arrival time from fromStopId to toStopId
     * starting at or after earliestBoardMinutesOfDay.
     */
    public ScheduledSegment findNextDeparture(
            RouteEntity route,
            String fromStopId,
            String toStopId,
            int earliestBoardMinutesOfDay,
            int extraDelayMinutes
    ) {
        List<RouteStopEntity> orderedStops = route.getStops();
        int fromIdx = indexOfStop(orderedStops, fromStopId);
        int toIdx = indexOfStop(orderedStops, toStopId);
        if (fromIdx < 0 || toIdx < 0 || fromIdx == toIdx) {
            throw new IllegalArgumentException("Invalid stop pair for route " + route.getId());
        }

        boolean outbound = fromIdx < toIdx;
        String direction = outbound ? "OUTBOUND" : "RETURN";
        int offsetFromTerminal = computeOffsetFromTerminal(orderedStops, fromIdx, outbound, route.getMinutesPerStop());
        int rideMinutes = computeSegmentRideMinutes(orderedStops, fromIdx, toIdx, route.getMinutesPerStop());

        List<RouteDepartureEntity> departures =
                departureRepository.findByRouteIdAndDirectionOrderByDepartureTimeAsc(route.getId(), direction);

        if (departures.isEmpty()) {
            // Fallback for user-created routes without explicit departures yet
            int boardMin = earliestBoardMinutesOfDay + extraDelayMinutes;
            return new ScheduledSegment(
                    direction,
                    boardMin,
                    boardMin + rideMinutes,
                    extraDelayMinutes,
                    rideMinutes,
                    false
            );
        }

        ScheduledSegment sameDay = findFirstMatch(
                departures, offsetFromTerminal, extraDelayMinutes, earliestBoardMinutesOfDay, rideMinutes, direction, 0
        );
        if (sameDay != null) {
            return sameDay;
        }

        // Next operating day's first departure
        return findFirstMatch(
                departures, offsetFromTerminal, extraDelayMinutes, earliestBoardMinutesOfDay, rideMinutes, direction, MINUTES_PER_DAY
        );
    }

    private ScheduledSegment findFirstMatch(
            List<RouteDepartureEntity> departures,
            int offsetFromTerminal,
            int extraDelayMinutes,
            int earliestBoardMinutesOfDay,
            int rideMinutes,
            String direction,
            int dayOffsetMinutes
    ) {
        for (RouteDepartureEntity dep : departures) {
            int terminalMin = toMinutesOfDay(dep.getDepartureTime()) + dayOffsetMinutes;
            int stopDepartureMin = terminalMin + offsetFromTerminal + extraDelayMinutes;
            if (stopDepartureMin >= earliestBoardMinutesOfDay) {
                int waiting = stopDepartureMin - earliestBoardMinutesOfDay;
                return new ScheduledSegment(
                        direction,
                        stopDepartureMin,
                        stopDepartureMin + rideMinutes,
                        waiting,
                        rideMinutes,
                        dep.isVerified()
                );
            }
        }
        return null;
    }

    private int indexOfStop(List<RouteStopEntity> stops, String stopId) {
        for (int i = 0; i < stops.size(); i++) {
            if (stops.get(i).getStop().getId().equalsIgnoreCase(stopId)) {
                return i;
            }
        }
        return -1;
    }

    private int computeOffsetFromTerminal(
            List<RouteStopEntity> stops,
            int stopIndex,
            boolean outbound,
            int fallbackMinutesPerStop
    ) {
        if (outbound) {
            int sum = 0;
            for (int i = 1; i <= stopIndex; i++) {
                sum += segmentMinutes(stops.get(i), fallbackMinutesPerStop);
            }
            return sum;
        } else {
            int sum = 0;
            for (int i = stops.size() - 1; i > stopIndex; i--) {
                sum += segmentMinutes(stops.get(i), fallbackMinutesPerStop);
            }
            return sum;
        }
    }

    private int computeSegmentRideMinutes(
            List<RouteStopEntity> stops,
            int fromIdx,
            int toIdx,
            int fallbackMinutesPerStop
    ) {
        int low = Math.min(fromIdx, toIdx);
        int high = Math.max(fromIdx, toIdx);
        int sum = 0;
        for (int i = low + 1; i <= high; i++) {
            sum += segmentMinutes(stops.get(i), fallbackMinutesPerStop);
        }
        return sum;
    }

    private int segmentMinutes(RouteStopEntity stopEntry, int fallback) {
        return stopEntry.getMinutesFromPrevious() > 0 ? stopEntry.getMinutesFromPrevious() : fallback;
    }

    private String normalizeDirection(String direction) {
        if (direction == null || direction.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Direction is required (OUTBOUND or RETURN)");
        }
        String normalized = direction.trim().toUpperCase(Locale.ROOT);
        if (!normalized.equals("OUTBOUND") && !normalized.equals("RETURN")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Direction must be OUTBOUND or RETURN");
        }
        return normalized;
    }

    private String normalizeId(String id) {
        return id.trim().toUpperCase(Locale.ROOT);
    }

    public static int toMinutesOfDay(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }

    public static String formatMinutes(int totalMinutes) {
        int dayOffset = Math.floorDiv(totalMinutes, MINUTES_PER_DAY);
        int mod = Math.floorMod(totalMinutes, MINUTES_PER_DAY);
        LocalTime time = LocalTime.of(mod / 60, mod % 60);
        return dayOffset > 0 ? time + " (+1d)" : time.toString();
    }
}
