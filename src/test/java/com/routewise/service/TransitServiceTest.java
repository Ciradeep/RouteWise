package com.routewise.service;

import com.routewise.model.Route;
import com.routewise.model.Stop;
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
class TransitServiceTest {

    @Autowired
    private TransitService transitService;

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

    @Test
    void createStopAndRoutePersistInDatabase() {
        Stop museum = transitService.createStop("s7", "Science Museum", "Zone 2", "bus");
        assertEquals("S7", museum.id());
        assertEquals("BUS", museum.type());
        assertTrue(transitService.findStopById("S7").isPresent());

        Route shuttle = transitService.createRoute("r5", "b30", "Museum Loop", "bus", List.of("S2", "S7"), 15, 7);
        assertEquals("R5", shuttle.id());
        assertEquals(List.of("S2", "S7"), shuttle.stopIds());
    }

    @Test
    void createStopRejectsDuplicatesAndCreateRouteRejectsUnknownStops() {
        ResponseStatusException duplicate = assertThrows(
                ResponseStatusException.class,
                () -> transitService.createStop("S1", "Duplicate", "Zone 1", "METRO")
        );
        assertEquals(HttpStatus.CONFLICT, duplicate.getStatusCode());

        ResponseStatusException unknownStop = assertThrows(
                ResponseStatusException.class,
                () -> transitService.createRoute("R9", "X1", "Bad Route", "BUS", List.of("S1", "S999"), 10, 5)
        );
        assertEquals(HttpStatus.BAD_REQUEST, unknownStop.getStatusCode());
    }
}
