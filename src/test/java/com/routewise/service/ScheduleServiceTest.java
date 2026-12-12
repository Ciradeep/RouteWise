package com.routewise.service;

import com.routewise.entity.RouteEntity;
import com.routewise.model.RouteDeparture;
import com.routewise.repository.RouteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ScheduleServiceTest {

    @Autowired
    private ScheduleService scheduleService;

    @Autowired
    private RouteRepository routeRepository;

    @Test
    void getDeparturesForRouteReturnsEstimatedTimetable() {
        List<RouteDeparture> departures = scheduleService.getDeparturesForRoute("R_90A");
        assertFalse(departures.isEmpty());
        assertFalse(departures.get(0).verified());
    }

    @Test
    void findNextDepartureCalculatesWaitingAndArrivalTime() {
        RouteEntity route90A = routeRepository.findById("R_90A").orElseThrow();
        ScheduleService.ScheduledSegment seg = scheduleService.findNextDeparture(
                route90A, "CBE_UKK", "CBE_APT",
                ScheduleService.toMinutesOfDay(LocalTime.of(9, 0)), 0
        );

        assertEquals("OUTBOUND", seg.direction());
        assertEquals("09:05", seg.formattedDeparture());
        assertEquals("09:35", seg.formattedArrival());
        assertEquals(5, seg.waitingMinutes());
        assertEquals(30, seg.rideMinutes());
    }

    @Test
    void findNextDepartureWrapsToNextDayAfterLastBus() {
        RouteEntity route90A = routeRepository.findById("R_90A").orElseThrow();
        ScheduleService.ScheduledSegment seg = scheduleService.findNextDeparture(
                route90A, "CBE_UKK", "CBE_APT",
                ScheduleService.toMinutesOfDay(LocalTime.of(23, 30)), 0
        );

        assertTrue(seg.formattedDeparture().contains("(+1d)"));
    }

    @Test
    void addDeparturePersistsVerifiedSchedule() {
        RouteDeparture added = scheduleService.addDeparture("R_90A", "outbound", LocalTime.of(9, 2), true);
        assertEquals("OUTBOUND", added.direction());
        assertEquals("09:02", added.departureTime());
        assertTrue(added.verified());
    }
}
