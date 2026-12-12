package com.routewise.controller;

import com.routewise.model.AlertStatus;
import com.routewise.model.ServiceAlert;
import com.routewise.service.AlertService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

/**
 * Exposes REST endpoints for reporting, viewing, and clearing live route alerts.
 */
@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    /**
     * Request payload for reporting a route delay or suspension.
     */
    public record CreateAlertRequest(
            String routeId,
            String status,
            int delayMinutes,
            String reason
    ) {
    }

    /**
     * Returns all active service alerts.
     */
    @GetMapping
    public List<ServiceAlert> getAllAlerts() {
        return alertService.getAllAlerts();
    }

    /**
     * Reports or updates an alert for a route.
     */
    @PostMapping
    public ResponseEntity<ServiceAlert> reportAlert(@RequestBody CreateAlertRequest request) {
        AlertStatus status = parseStatus(request.status());
        ServiceAlert alert = alertService.reportAlert(
                request.routeId(),
                status,
                request.delayMinutes(),
                request.reason()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(alert);
    }

    /**
     * Clears an active alert for a route, returning 204 if cleared or 404 if none existed.
     */
    @DeleteMapping("/{routeId}")
    public ResponseEntity<Void> clearAlert(@PathVariable String routeId) {
        return alertService.clearAlert(routeId)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    private AlertStatus parseStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Alert status is required");
        }
        try {
            return AlertStatus.valueOf(rawStatus.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status '" + rawStatus + "'. Use DELAYED, DISRUPTED, CANCELLED, or SUSPENDED."
            );
        }
    }
}
