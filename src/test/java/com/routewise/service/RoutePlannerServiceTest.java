package com.routewise.service;

import com.routewise.model.AlertStatus;
import com.routewise.model.TripPlan;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class RoutePlannerServiceTest {

    @Autowired
    private AlertService alertService;

    @Autowired
    private RoutePlannerService planner;

    @Test
    void planTripFindsDirectScheduledBusAndAlternatives() {
        TripPlan plan = planner.planTrip("CBE_UKK", "CBE_APT", LocalTime.of(9, 0));

        assertEquals("09:05", plan.departureTime());
        assertEquals("09:35", plan.arrivalTime());
        assertEquals(35, plan.estimatedMinutes());
        assertEquals(5, plan.waitingMinutes());
        assertEquals(30, plan.rideMinutes());
        assertEquals(0, plan.transfers());
        assertEquals("90A", plan.legs().get(0).routeCode());
        assertFalse(plan.alternatives().isEmpty());
    }

    @Test
    void planTripFindsMultiBusTransferJourney() {
        TripPlan plan = planner.planTrip("CBE_PDN", "CBE_MRM", LocalTime.of(8, 30));

        assertEquals(1, plan.transfers());
        assertEquals(2, plan.legs().size());
        assertEquals("4A", plan.legs().get(0).routeCode());
        assertTrue(plan.legs().get(1).routeCode().equals("70") || plan.legs().get(1).routeCode().equals("1D"));
    }

    @Test
    void planTripReroutesAroundCancelledRouteAndSurfacesAlert() {
        alertService.reportAlert("R_90A", AlertStatus.CANCELLED, 0, "Depot strike");

        TripPlan plan = planner.planTrip("CBE_UKK", "CBE_APT", LocalTime.of(9, 0));

        assertTrue(plan.legs().stream().noneMatch(l -> l.routeId().equals("R_90A")));
        assertEquals(1, plan.transfers());
        assertEquals(1, plan.activeAlerts().size());
        assertEquals("R_90A", plan.activeAlerts().get(0).routeId());
    }

    @Test
    void planTripAccountsForRouteDelayInDepartureAndWait() {
        alertService.reportAlert("R_90A", AlertStatus.DELAYED, 10, "Peak traffic");

        TripPlan plan = planner.planTrip("CBE_UKK", "CBE_APT", LocalTime.of(9, 0));

        assertFalse(plan.activeAlerts().isEmpty());
        assertTrue(plan.estimatedMinutes() > 35);
    }

    @Test
    void planTripThrows404WhenAllAirportPathsSuspended() {
        alertService.reportAlert("R_90A", AlertStatus.SUSPENDED, 0, "Road closure");
        alertService.reportAlert("R_20A", AlertStatus.CANCELLED, 0, "Cancelled");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> planner.planTrip("CBE_UKK", "CBE_APT", LocalTime.of(9, 0))
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void planTripHandlesSameOriginAndDestination() {
        TripPlan plan = planner.planTrip("CBE_GND", "CBE_GND", LocalTime.of(9, 0));

        assertEquals(0, plan.estimatedMinutes());
        assertEquals(0, plan.transfers());
        assertTrue(plan.legs().isEmpty());
    }

    @Test
    void planTripThrows404ForUnknownStop() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> planner.planTrip("UNKNOWN", "CBE_APT", LocalTime.of(9, 0))
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
