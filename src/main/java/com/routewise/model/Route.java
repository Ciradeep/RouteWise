package com.routewise.model;

import java.util.List;

/**
 * Represents a transit route connecting an ordered sequence of stops.
 */
public record Route(
        String id,
        String code,
        String name,
        String mode,
        List<String> stopIds,
        int frequencyMinutes,
        int minutesPerStop,
        String operator,
        String dataSource,
        boolean routeVerified,
        boolean scheduleVerified,
        String scheduleNote
) {
    public Route {
        stopIds = List.copyOf(stopIds);
    }

    public Route(
            String id,
            String code,
            String name,
            String mode,
            List<String> stopIds,
            int frequencyMinutes,
            int minutesPerStop
    ) {
        this(
                id, code, name, mode, stopIds, frequencyMinutes, minutesPerStop,
                "TNSTC", "USER_ADDED", false, false,
                "User-added route schedule"
        );
    }
}
