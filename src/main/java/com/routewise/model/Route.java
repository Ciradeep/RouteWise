package com.routewise.model;

import java.util.List;

/**
 * Represents a transit line connecting an ordered sequence of stops.
 */
public record Route(
        String id,
        String code,
        String name,
        String mode,
        List<String> stopIds,
        int frequencyMinutes,
        int minutesPerStop
) {
    public Route {
        stopIds = List.copyOf(stopIds);
    }
}
