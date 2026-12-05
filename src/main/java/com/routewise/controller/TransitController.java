package com.routewise.controller;

import com.routewise.model.Route;
import com.routewise.model.Stop;
import com.routewise.service.TransitService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes REST endpoints for querying public transport stops and routes.
 */
@RestController
@RequestMapping("/api")
public class TransitController {

    private final TransitService transitService;

    public TransitController(TransitService transitService) {
        this.transitService = transitService;
    }

    /**
     * Returns every stop in the RouteWise network.
     */
    @GetMapping("/stops")
    public List<Stop> getAllStops() {
        return transitService.getAllStops();
    }

    /**
     * Returns a single stop by ID, or 404 if it does not exist.
     */
    @GetMapping("/stops/{id}")
    public ResponseEntity<Stop> getStopById(@PathVariable String id) {
        return ResponseEntity.of(transitService.findStopById(id));
    }

    /**
     * Returns all routes serving a stop, or 404 if the stop does not exist.
     */
    @GetMapping("/stops/{id}/routes")
    public ResponseEntity<List<Route>> getRoutesForStop(@PathVariable String id) {
        return transitService.findStopById(id)
                .map(stop -> ResponseEntity.ok(transitService.findRoutesServingStop(stop.id())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Returns every route in the RouteWise network.
     */
    @GetMapping("/routes")
    public List<Route> getAllRoutes() {
        return transitService.getAllRoutes();
    }

    /**
     * Returns a single route by ID, or 404 if it does not exist.
     */
    @GetMapping("/routes/{id}")
    public ResponseEntity<Route> getRouteById(@PathVariable String id) {
        return ResponseEntity.of(transitService.findRouteById(id));
    }
}
