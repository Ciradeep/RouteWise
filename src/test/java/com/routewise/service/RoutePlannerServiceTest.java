package com.routewise.service;

import com.routewise.model.TripPlan;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoutePlannerServiceTest {

    private final RoutePlannerService planner = new RoutePlannerService(new TransitService());

    @Test
    void planTripFindsDirectJourney() {
        TripPlan plan = planner.planTrip("S4", "S1");

        assertEquals(2, plan.totalHops());
        assertEquals(0, plan.transfers());
        assertEquals(1, plan.legs().size());
        assertEquals("M1", plan.legs().get(0).routeCode());
        assertEquals(List.of("S4", "S2", "S1"), plan.legs().get(0).stopIds());
    }

    @Test
    void planTripFindsTransferJourney() {
        TripPlan plan = planner.planTrip("s4", "s6");

        assertEquals(3, plan.totalHops());
        assertEquals(1, plan.transfers());
        assertEquals(2, plan.legs().size());
        assertEquals("M1", plan.legs().get(0).routeCode());
        assertEquals("S1", plan.legs().get(0).toStopId());
        assertEquals("M2", plan.legs().get(1).routeCode());
        assertEquals("S6", plan.legs().get(1).toStopId());
    }

    @Test
    void planTripFindsMultiTransferJourney() {
        TripPlan plan = planner.planTrip("S5", "S6");

        assertEquals(4, plan.totalHops());
        assertEquals(2, plan.transfers());
        assertEquals(List.of("B10", "M1", "M2"), plan.legs().stream().map(l -> l.routeCode()).toList());
    }

    @Test
    void planTripHandlesSameOriginAndDestination() {
        TripPlan plan = planner.planTrip("S1", "S1");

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
