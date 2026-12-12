package com.routewise.model;

/**
 * Represents a live service disruption or delay reported for a transit route.
 */
public record ServiceAlert(
        String routeId,
        AlertStatus status,
        int delayMinutes,
        String reason
) {
}
