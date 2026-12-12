package com.routewise.model;

/**
 * Represents a scheduled departure from a route's starting terminal for a direction.
 */
public record RouteDeparture(
        Long id,
        String routeId,
        String direction,
        String departureTime,
        boolean verified
) {
}
