package com.routewise.service;

import com.routewise.model.Route;
import com.routewise.model.Stop;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Provides access to public transport stops and routes in the RouteWise network.
 */
@Service
public class TransitService {

    private final List<Stop> stops = List.of(
            new Stop("S1", "Central Station", "Zone 1", "METRO"),
            new Stop("S2", "City Hall", "Zone 1", "METRO"),
            new Stop("S3", "Tech Park", "Zone 2", "BUS"),
            new Stop("S4", "University Campus", "Zone 2", "METRO"),
            new Stop("S5", "Harbor Pier", "Zone 3", "BUS"),
            new Stop("S6", "International Airport", "Zone 4", "METRO")
    );

    private final List<Route> routes = List.of(
            new Route("R1", "M1", "Blue Metro Line", "METRO", List.of("S1", "S2", "S4"), 6),
            new Route("R2", "M2", "Airport Express", "METRO", List.of("S1", "S6"), 15),
            new Route("R3", "B10", "Crosstown Shuttle", "BUS", List.of("S2", "S3", "S5"), 12)
    );

    /**
     * Returns all stops in the network.
     */
    public List<Stop> getAllStops() {
        return stops;
    }

    /**
     * Finds a stop by its identifier (case-insensitive).
     */
    public Optional<Stop> findStopById(String id) {
        return stops.stream()
                .filter(stop -> stop.id().equalsIgnoreCase(id))
                .findFirst();
    }

    /**
     * Returns all routes in the network.
     */
    public List<Route> getAllRoutes() {
        return routes;
    }

    /**
     * Finds a route by its identifier (case-insensitive).
     */
    public Optional<Route> findRouteById(String id) {
        return routes.stream()
                .filter(route -> route.id().equalsIgnoreCase(id))
                .findFirst();
    }

    /**
     * Returns all routes that pass through the given stop identifier.
     */
    public List<Route> findRoutesServingStop(String stopId) {
        return routes.stream()
                .filter(route -> route.stopIds().stream()
                        .anyMatch(id -> id.equalsIgnoreCase(stopId)))
                .toList();
    }
}
