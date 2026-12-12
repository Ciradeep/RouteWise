package com.routewise.service;

import com.routewise.entity.ServiceAlertEntity;
import com.routewise.model.AlertStatus;
import com.routewise.model.Route;
import com.routewise.model.ServiceAlert;
import com.routewise.repository.ServiceAlertRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Tracks persistent service delays, disruptions, cancellations, and suspensions per transit route.
 */
@Service
public class AlertService {

    private final TransitService transitService;
    private final ServiceAlertRepository alertRepository;

    public AlertService(TransitService transitService, ServiceAlertRepository alertRepository) {
        this.transitService = transitService;
        this.alertRepository = alertRepository;
    }

    /**
     * Returns all active service alerts sorted by route ID.
     */
    public List<ServiceAlert> getAllAlerts() {
        return alertRepository.findAllByOrderByRouteIdAsc().stream()
                .map(ServiceAlertEntity::toModel)
                .toList();
    }

    /**
     * Returns the active alert for a route, if one exists.
     */
    public Optional<ServiceAlert> findAlertForRoute(String routeId) {
        if (routeId == null || routeId.isBlank()) {
            return Optional.empty();
        }
        return alertRepository.findById(routeId.trim().toUpperCase(Locale.ROOT))
                .map(ServiceAlertEntity::toModel);
    }

    /**
     * Reports or updates a delay, disruption, cancellation, or suspension alert for a route.
     */
    public ServiceAlert reportAlert(String routeId, AlertStatus status, int delayMinutes, String reason) {
        Route route = transitService.findRouteById(routeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Route not found: " + routeId
                ));

        if (status == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Alert status is required");
        }
        if (status == AlertStatus.DELAYED && delayMinutes <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "delayMinutes must be greater than 0 for DELAYED alerts"
            );
        }
        if (delayMinutes < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "delayMinutes cannot be negative");
        }

        boolean unavailable = status == AlertStatus.SUSPENDED || status == AlertStatus.CANCELLED;
        int normalizedDelay = unavailable ? 0 : delayMinutes;
        String normalizedReason = (reason == null || reason.isBlank()) ? "Service disruption" : reason.trim();
        ServiceAlertEntity saved = alertRepository.save(
                new ServiceAlertEntity(route.id(), status, normalizedDelay, normalizedReason)
        );
        return saved.toModel();
    }

    /**
     * Clears an active alert for a route, returning true if an alert existed.
     */
    public boolean clearAlert(String routeId) {
        Route route = transitService.findRouteById(routeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Route not found: " + routeId
                ));
        if (!alertRepository.existsById(route.id())) {
            return false;
        }
        alertRepository.deleteById(route.id());
        return true;
    }
}
