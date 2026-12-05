package com.routewise.service;

import com.routewise.model.Route;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransitServiceTest {

    private final TransitService transitService = new TransitService();

    @Test
    void getAllStopsReturnsConfiguredNetwork() {
        assertEquals(6, transitService.getAllStops().size());
    }

    @Test
    void findStopByIdIsCaseInsensitive() {
        var stop = transitService.findStopById("s1");
        assertTrue(stop.isPresent());
        assertEquals("Central Station", stop.get().name());
    }

    @Test
    void findStopByIdReturnsEmptyWhenMissing() {
        assertTrue(transitService.findStopById("S999").isEmpty());
    }

    @Test
    void findRoutesServingStopReturnsMatchingLines() {
        List<Route> servingCentral = transitService.findRoutesServingStop("S1");
        assertEquals(2, servingCentral.size());
        assertEquals(List.of("R1", "R2"), servingCentral.stream().map(Route::id).toList());
    }
}
