package com.routewise.controller;

import com.routewise.model.TripPlan;
import com.routewise.service.RoutePlannerService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalTime;

/**
 * Exposes the RouteWise scheduled trip planning endpoint.
 */
@RestController
@RequestMapping("/api")
public class TripPlannerController {

    private final RoutePlannerService routePlannerService;

    public TripPlannerController(RoutePlannerService routePlannerService) {
        this.routePlannerService = routePlannerService;
    }

    /**
     * Plans the fastest scheduled transit journey and alternative routes between two stops.
     */
    @GetMapping("/plan")
    public TripPlan planTrip(
            @RequestParam String from,
            @RequestParam String to,
            @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime time
    ) {
        return time != null
                ? routePlannerService.planTrip(from, to, time)
                : routePlannerService.planTrip(from, to);
    }
}
