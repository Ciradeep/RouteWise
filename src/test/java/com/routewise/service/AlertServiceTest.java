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
        ServiceAlert saved = alertService.reportAlert("r2", AlertStatus.DELAYED, 10, "Signal issue");

        assertEquals("R2", saved.routeId());
        assertEquals(AlertStatus.DELAYED, saved.status());
        assertEquals(10, saved.delayMinutes());
        assertEquals(1, alertService.getAllAlerts().size());

        assertTrue(alertService.clearAlert("R2"));
        assertFalse(alertService.clearAlert("R2"));
        assertTrue(alertService.getAllAlerts().isEmpty());
    }

    @Test
    void reportSuspendedNormalizesDelayToZero() {
        ServiceAlert saved = alertService.reportAlert("R1", AlertStatus.SUSPENDED, 15, "Power outage");

        assertEquals(AlertStatus.SUSPENDED, saved.status());
        assertEquals(0, saved.delayMinutes());
    }

    @Test
    void reportAlertValidatesRouteAndDelay() {
        ResponseStatusException missingRoute = assertThrows(
                ResponseStatusException.class,
                () -> alertService.reportAlert("R999", AlertStatus.DELAYED, 5, "Unknown")
        );
        assertEquals(HttpStatus.NOT_FOUND, missingRoute.getStatusCode());

        ResponseStatusException invalidDelay = assertThrows(
                ResponseStatusException.class,
                () -> alertService.reportAlert("R1", AlertStatus.DELAYED, 0, "Zero delay")
        );
        assertEquals(HttpStatus.BAD_REQUEST, invalidDelay.getStatusCode());
    }
}
