package com.routewise.model;

import java.util.List;

/**
 * Represents one continuous ride on a single route between two stops, including schedule timing.
 */
public record TripLeg(
        String routeId,
        String routeCode,
        String routeName,
        String mode,
        String direction,
        String fromStopId,
        String fromStopName,
        String toStopId,
        String toStopName,
        String departureTime,
        String arrivalTime,
        int waitingMinutes,
        int rideMinutes,
        int estimatedMinutes,
        int delayMinutes,
        boolean routeVerified,
        boolean scheduleVerified,
        String alertStatus,
        String alertReason,
        List<String> stopIds,
        List<String> stopNames
) {
    public TripLeg {
        stopIds = List.copyOf(stopIds);
        stopNames = List.copyOf(stopNames);
    }
}
