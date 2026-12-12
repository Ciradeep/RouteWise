package com.routewise.service;

import com.routewise.entity.RouteEntity;
import com.routewise.entity.StopEntity;
import com.routewise.model.Route;
import com.routewise.model.Stop;
import com.routewise.repository.RouteRepository;
import com.routewise.repository.StopRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Provides persistent CRUD and query access to public transport stops and routes.
 */
@Service
public class TransitService {

    private final StopRepository stopRepository;
    private final RouteRepository routeRepository;

    public TransitService(StopRepository stopRepository, RouteRepository routeRepository) {
        this.stopRepository = stopRepository;
        this.routeRepository = routeRepository;
    }

    /**
     * Returns all stops in the network ordered by ID.
     */
    public List<Stop> getAllStops() {
        return stopRepository.findAllByOrderByIdAsc().stream()
                .map(StopEntity::toModel)
                .toList();
    }

    /**
     * Finds a stop by its identifier (case-insensitive).
     */
    public Optional<Stop> findStopById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return stopRepository.findById(normalizeId(id)).map(StopEntity::toModel);
    }

    /**
     * Creates and persists a new stop in the database.
     */
    public Stop createStop(String id, String name, String zone, String type) {
        String normalizedId = normalizeId(id);
        if (stopRepository.existsById(normalizedId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stop already exists: " + normalizedId);
        }
        StopEntity entity = new StopEntity(
                normalizedId,
                name.trim(),
                zone.trim(),
                type.trim().toUpperCase(Locale.ROOT)
        );
        return stopRepository.save(entity).toModel();
    }

    /**
     * Returns all routes in the network ordered by ID.
     */
    public List<Route> getAllRoutes() {
        return routeRepository.findAllByOrderByIdAsc().stream()
                .map(RouteEntity::toModel)
                .toList();
    }

    /**
     * Finds a route by its identifier (case-insensitive).
     */
    public Optional<Route> findRouteById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return routeRepository.findById(normalizeId(id)).map(RouteEntity::toModel);
    }

    /**
     * Creates and persists a new route connecting existing stops.
     */
    public Route createRoute(
            String id,
            String code,
            String name,
            String mode,
            List<String> stopIds,
            int frequencyMinutes,
            int minutesPerStop
    ) {
        String normalizedId = normalizeId(id);
        if (routeRepository.existsById(normalizedId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Route already exists: " + normalizedId);
        }

        List<String> normalizedStopIds = stopIds.stream()
                .map(this::normalizeId)
                .toList();
        if (normalizedStopIds.size() < 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A route must contain at least 2 stops");
        }
        for (String stopId : normalizedStopIds) {
            if (!stopRepository.existsById(stopId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown stop ID: " + stopId);
            }
        }

        RouteEntity entity = new RouteEntity(
                normalizedId,
                code.trim().toUpperCase(Locale.ROOT),
                name.trim(),
                mode.trim().toUpperCase(Locale.ROOT),
                normalizedStopIds,
                frequencyMinutes,
                minutesPerStop
        );
        return routeRepository.save(entity).toModel();
    }

    /**
     * Returns all routes that pass through the given stop identifier.
     */
    public List<Route> findRoutesServingStop(String stopId) {
        String normalizedStopId = normalizeId(stopId);
        return getAllRoutes().stream()
                .filter(route -> route.stopIds().contains(normalizedStopId))
                .toList();
    }

    private String normalizeId(String id) {
        return id.trim().toUpperCase(Locale.ROOT);
    }
}
