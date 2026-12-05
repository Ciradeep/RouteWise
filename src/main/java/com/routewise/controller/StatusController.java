package com.routewise.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Handles system status requests for RouteWise.
 */
@RestController
@RequestMapping("/api")
public class StatusController {

    /**
     * Represents the JSON payload returned by the status endpoint.
     */
    public record StatusResponse(
            String service,
            String status,
            String description,
            String version
    ) {
    }

    /**
     * Returns basic service health and metadata.
     */
    @GetMapping("/status")
    public StatusResponse getStatus() {
        return new StatusResponse(
                "RouteWise",
                "UP",
                "Public transport intelligence system",
                "0.1.0"
        );
    }
}
