package com.routewise.model;

/**
 * Represents a public transport stop or station in the RouteWise network.
 */
public record Stop(
        String id,
        String name,
        String zone,
        String type
) {
}
