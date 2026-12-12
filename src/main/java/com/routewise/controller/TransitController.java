package com.routewise.controller;

import com.routewise.model.Route;
import com.routewise.model.RouteDeparture;
import com.routewise.model.Stop;
import com.routewise.service.ScheduleService;
import com.routewise.service.TransitService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalTime;
import java.util.List;

/**
 * Exposes REST endpoints for querying and creating public transport stops, routes, and schedules.
 */
@RestController
@RequestMapping("/api")
public class TransitController {

    private final TransitService transitService;
    private final ScheduleService scheduleService;

    public TransitController(TransitService transitService, ScheduleService scheduleService) {
        this.transitService = transitService;
        this.scheduleService = scheduleService;
    }

    /**
     * Request payload for creating a new stop.
     */
    public record CreateStopRequest(
            @NotBlank String id,
            @NotBlank String name,
            @NotBlank String zone,
            @NotBlank String type
    ) {
    }

    /**
     * Request payload for creating a new route.
     */
    public record CreateRouteRequest(
            @NotBlank String id,
            @NotBlank String code,
            @NotBlank String name,
            @NotBlank String mode,
            @NotEmpty List<@NotBlank String> stopIds,
            @Positive int frequencyMinutes,
            @Positive int minutesPerStop
    ) {
    }

    /**
     * Request payload for adding a departure time to a route timetable.
     */
    public record CreateDepartureRequest(
            @NotBlank String direction,
            @NotNull LocalTime departureTime,
            boolean verified
    ) {
    }

    /**
     * Returns every stop in the RouteWise network.
     */
    @GetMapping("/stops")
    public List<Stop> getAllStops() {
        return transitService.getAllStops();
    }

    /**
     * Creates a new stop in the network.
     */
    @PostMapping("/stops")
    public ResponseEntity<Stop> createStop(@Valid @RequestBody CreateStopRequest request) {
        Stop created = transitService.createStop(
                request.id(),
                request.name(),
                request.zone(),
                request.type()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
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
     * Creates a new route connecting existing stops.
     */
    @PostMapping("/routes")
    public ResponseEntity<Route> createRoute(@Valid @RequestBody CreateRouteRequest request) {
        Route created = transitService.createRoute(
                request.id(),
                request.code(),
                request.name(),
                request.mode(),
                request.stopIds(),
                request.frequencyMinutes(),
                request.minutesPerStop()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Returns a single route by ID, or 404 if it does not exist.
     */
    @GetMapping("/routes/{id}")
    public ResponseEntity<Route> getRouteById(@PathVariable String id) {
        return ResponseEntity.of(transitService.findRouteById(id));
    }

    /**
     * Returns scheduled departures for a route.
     */
    @GetMapping("/routes/{id}/departures")
    public List<RouteDeparture> getRouteDepartures(@PathVariable String id) {
        return scheduleService.getDeparturesForRoute(id);
    }

    /**
     * Adds a scheduled departure time to a route.
     */
    @PostMapping("/routes/{id}/departures")
    public ResponseEntity<RouteDeparture> addRouteDeparture(
            @PathVariable String id,
            @Valid @RequestBody CreateDepartureRequest request
    ) {
        RouteDeparture created = scheduleService.addDeparture(
                id,
                request.direction(),
                request.departureTime(),
                request.verified()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
