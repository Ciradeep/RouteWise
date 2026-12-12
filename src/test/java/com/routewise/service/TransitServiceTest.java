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
    void getAllStopsAndRoutesReturnCoimbatoreNetwork() {
        assertEquals(30, transitService.getAllStops().size());
        assertEquals(7, transitService.getAllRoutes().size());
        Route route7 = transitService.findRouteById("R_7").orElseThrow();
        assertEquals("CBE_GPK", route7.stopIds().get(0));
        assertEquals("CBE_GPK", route7.stopIds().get(route7.stopIds().size() - 1));
    }

    @Test
    void findStopByIdIsCaseInsensitive() {
        var stop = transitService.findStopById("cbe_gnd");
        assertTrue(stop.isPresent());
        assertEquals("Gandhipuram Town Bus Stand", stop.get().name());
        assertTrue(stop.get().verified());
    }

    @Test
    void findStopByIdReturnsEmptyWhenMissing() {
        assertTrue(transitService.findStopById("CBE_999").isEmpty());
    }

    @Test
    void findRoutesServingStopReturnsAirportBuses() {
        List<Route> airportRoutes = transitService.findRoutesServingStop("CBE_APT");
        assertEquals(2, airportRoutes.size());
        assertEquals(List.of("R_20A", "R_90A"), airportRoutes.stream().map(Route::id).toList());
    }

    @Test
    void createStopAndRoutePersistInDatabase() {
        Stop rsPuram = transitService.createStop("cbe_rs", "R.S. Puram", "West Central", "bus_stop");
        assertEquals("CBE_RS", rsPuram.id());
        assertEquals("BUS_STOP", rsPuram.type());
        assertEquals("USER_ADDED", rsPuram.dataSource());
        assertTrue(transitService.findStopById("CBE_RS").isPresent());

        Route route10B = transitService.createRoute(
                "r_10b", "10b", "Saibaba Colony - Kalapatti", "bus",
                List.of("CBE_SBC", "CBE_GND", "CBE_PLM"), 20, 5
        );
        assertEquals("R_10B", route10B.id());
        assertEquals(List.of("CBE_SBC", "CBE_GND", "CBE_PLM"), route10B.stopIds());
    }

    @Test
    void createStopRejectsDuplicatesAndCreateRouteRejectsUnknownStops() {
        ResponseStatusException duplicate = assertThrows(
                ResponseStatusException.class,
                () -> transitService.createStop("CBE_GND", "Duplicate", "Central", "BUS_HUB")
        );
        assertEquals(HttpStatus.CONFLICT, duplicate.getStatusCode());

        ResponseStatusException unknownStop = assertThrows(
                ResponseStatusException.class,
                () -> transitService.createRoute("R_BAD", "X1", "Bad Route", "BUS", List.of("CBE_GND", "CBE_999"), 10, 5)
        );
        assertEquals(HttpStatus.BAD_REQUEST, unknownStop.getStatusCode());
    }
}
