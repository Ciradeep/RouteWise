package com.routewise.model;

/**
 * Represents a public transport stop or bus hub in the RouteWise network.
 */
public record Stop(
        String id,
        String name,
        String zone,
        String type,
        String dataSource,
        boolean verified
) {
    public Stop(String id, String name, String zone, String type) {
        this(id, name, zone, type, "USER_ADDED", false);
    }
}
