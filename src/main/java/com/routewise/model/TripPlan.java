package com.routewise.model;

import java.util.List;

/**
 * Represents a recommended transit journey from an origin stop to a destination stop.
 */
public record TripPlan(
        String fromStopId,
        String fromStopName,
        String toStopId,
        String toStopName,
        int estimatedMinutes,
        int totalHops,
        int transfers,
        List<TripLeg> legs
) {
    public TripPlan {
        legs = List.copyOf(legs);
    }
}
