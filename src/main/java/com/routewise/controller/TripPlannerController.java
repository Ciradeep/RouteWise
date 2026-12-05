package com.routewise.controller;

import com.routewise.model.TripPlan;
import com.routewise.service.RoutePlannerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the RouteWise trip planning endpoint.
 */
@RestController
@RequestMapping("/api")
public class TripPlannerController {

    private final RoutePlannerService routePlannerService;

    public TripPlannerController(RoutePlannerService routePlannerService) {
        this.routePlannerService = routePlannerService;
    }

    /**
     * Plans a shortest-hop transit journey between two stop IDs.
     */
    @GetMapping("/plan")
    public TripPlan planTrip(@RequestParam String from, @RequestParam String to) {
        return routePlannerService.planTrip(from, to);
    }
}
