package com.routewise.model;

import java.util.List;

/**
 * Represents a scheduled transit journey from an origin stop to a destination stop,
 * along with relevant alerts and alternative journey options.
 */
public record TripPlan(
        String fromStopId,
        String fromStopName,
        String toStopId,
        String toStopName,
        String requestedDepartureTime,
        String departureTime,
        String arrivalTime,
        int estimatedMinutes,
        int waitingMinutes,
        int rideMinutes,
        int transferMinutes,
        int totalHops,
        int transfers,
        List<TripLeg> legs,
        List<ServiceAlert> activeAlerts,
        List<TripPlan> alternatives,
        String scheduleNotice
) {
    public TripPlan {
        legs = List.copyOf(legs);
        activeAlerts = List.copyOf(activeAlerts);
        alternatives = List.copyOf(alternatives);
    }
}
