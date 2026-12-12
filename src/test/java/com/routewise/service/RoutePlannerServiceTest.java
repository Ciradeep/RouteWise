package com.routewise.service;

import com.routewise.model.AlertStatus;
import com.routewise.model.TripPlan;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    void planTripFindsDirectJourneyWithEstimatedTime() {
        TripPlan plan = planner.planTrip("S4", "S1");

        assertEquals(6, plan.estimatedMinutes());
        assertEquals(2, plan.totalHops());
        assertEquals(0, plan.transfers());
        assertEquals(1, plan.legs().size());
        assertEquals("M1", plan.legs().get(0).routeCode());
        assertEquals(6, plan.legs().get(0).estimatedMinutes());
        assertEquals(List.of("S4", "S2", "S1"), plan.legs().get(0).stopIds());
    }

    @Test
    void planTripFindsFastestTransferJourneyWhenNoDelays() {
        TripPlan plan = planner.planTrip("s4", "s6");

        assertEquals(20, plan.estimatedMinutes());
        assertEquals(3, plan.totalHops());
        assertEquals(1, plan.transfers());
        assertEquals(2, plan.legs().size());
        assertEquals("M1", plan.legs().get(0).routeCode());
        assertEquals("M2", plan.legs().get(1).routeCode());
    }

    @Test
    void planTripIncludesMinorDelayWhenStillFastest() {
        alertService.reportAlert("R2", AlertStatus.DELAYED, 2, "Minor signal check");

        TripPlan plan = planner.planTrip("S4", "S6");

        assertEquals(22, plan.estimatedMinutes());
        assertEquals(List.of("M1", "M2"), plan.legs().stream().map(l -> l.routeCode()).toList());
        assertEquals(2, plan.legs().get(1).delayMinutes());
    }

    @Test
    void planTripReroutesAroundMajorDelay() {
        alertService.reportAlert("R2", AlertStatus.DELAYED, 10, "Heavy congestion");

        TripPlan plan = planner.planTrip("S4", "S6");

        assertEquals(24, plan.estimatedMinutes());
        assertEquals(2, plan.totalHops());
        assertEquals(0, plan.transfers());
        assertEquals(1, plan.legs().size());
        assertEquals("B20", plan.legs().get(0).routeCode());
        assertEquals(List.of("S4", "S3", "S6"), plan.legs().get(0).stopIds());
    }

    @Test
    void planTripAvoidsSuspendedRoute() {
        alertService.reportAlert("R2", AlertStatus.SUSPENDED, 0, "Track maintenance");

        TripPlan plan = planner.planTrip("S4", "S6");

        assertEquals(24, plan.estimatedMinutes());
        assertEquals("B20", plan.legs().get(0).routeCode());
    }

    @Test
    void planTripThrows404WhenAllPathsSuspended() {
        alertService.reportAlert("R2", AlertStatus.SUSPENDED, 0, "Maintenance");
        alertService.reportAlert("R4", AlertStatus.SUSPENDED, 0, "Road closure");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> planner.planTrip("S4", "S6")
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void planTripHandlesSameOriginAndDestination() {
        TripPlan plan = planner.planTrip("S1", "S1");

        assertEquals(0, plan.estimatedMinutes());
        assertEquals(0, plan.totalHops());
        assertEquals(0, plan.transfers());
        assertTrue(plan.legs().isEmpty());
    }

    @Test
    void planTripThrows404ForUnknownStop() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> planner.planTrip("UNKNOWN", "S6")
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
