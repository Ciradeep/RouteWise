package com.routewise.service;

import com.routewise.model.AlertStatus;
import com.routewise.model.ServiceAlert;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class AlertServiceTest {

    @Autowired
    private AlertService alertService;

    @Test
    void reportAndClearAlertUpdatesActiveAlerts() {
        ServiceAlert saved = alertService.reportAlert("r_90a", AlertStatus.DELAYED, 15, "Avinashi Road traffic");

        assertEquals("R_90A", saved.routeId());
        assertEquals(AlertStatus.DELAYED, saved.status());
        assertEquals(15, saved.delayMinutes());
        assertEquals(1, alertService.getAllAlerts().size());

        assertTrue(alertService.clearAlert("R_90A"));
        assertFalse(alertService.clearAlert("R_90A"));
        assertTrue(alertService.getAllAlerts().isEmpty());
    }

    @Test
    void reportCancelledAndDisruptedAlertsNormalizeDelay() {
        ServiceAlert disrupted = alertService.reportAlert("R_70", AlertStatus.DISRUPTED, 8, "Road work");
        assertEquals(AlertStatus.DISRUPTED, disrupted.status());
        assertEquals(8, disrupted.delayMinutes());

        ServiceAlert cancelled = alertService.reportAlert("R_1D", AlertStatus.CANCELLED, 20, "Trip cancelled");
        assertEquals(AlertStatus.CANCELLED, cancelled.status());
        assertEquals(0, cancelled.delayMinutes());
    }

    @Test
    void reportAlertValidatesRouteAndDelay() {
        ResponseStatusException missingRoute = assertThrows(
                ResponseStatusException.class,
                () -> alertService.reportAlert("R_999", AlertStatus.DELAYED, 5, "Unknown")
        );
        assertEquals(HttpStatus.NOT_FOUND, missingRoute.getStatusCode());

        ResponseStatusException invalidDelay = assertThrows(
                ResponseStatusException.class,
                () -> alertService.reportAlert("R_70", AlertStatus.DELAYED, 0, "Zero delay")
        );
        assertEquals(HttpStatus.BAD_REQUEST, invalidDelay.getStatusCode());
    }
}
