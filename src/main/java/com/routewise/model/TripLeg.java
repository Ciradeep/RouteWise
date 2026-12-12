package com.routewise.model;

import java.util.List;

/**
 * Represents one continuous ride on a single route between two stops.
 */
public record TripLeg(
        String routeId,
        String routeCode,
        String routeName,
        String mode,
        String fromStopId,
        String fromStopName,
        String toStopId,
        String toStopName,
        int estimatedMinutes,
        int delayMinutes,
        List<String> stopIds
) {
    public TripLeg {
        stopIds = List.copyOf(stopIds);
    }
}
