package com.routewise.config;

import com.routewise.entity.RouteEntity;
import com.routewise.entity.StopEntity;
import com.routewise.repository.RouteRepository;
import com.routewise.repository.StopRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds the initial RouteWise transit network when the database is empty.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final StopRepository stopRepository;
    private final RouteRepository routeRepository;

    public DataInitializer(StopRepository stopRepository, RouteRepository routeRepository) {
        this.stopRepository = stopRepository;
        this.routeRepository = routeRepository;
    }

    @Override
    public void run(String... args) {
        if (stopRepository.count() == 0) {
            stopRepository.saveAll(List.of(
                    new StopEntity("S1", "Central Station", "Zone 1", "METRO"),
                    new StopEntity("S2", "City Hall", "Zone 1", "METRO"),
                    new StopEntity("S3", "Tech Park", "Zone 2", "BUS"),
                    new StopEntity("S4", "University Campus", "Zone 2", "METRO"),
                    new StopEntity("S5", "Harbor Pier", "Zone 3", "BUS"),
                    new StopEntity("S6", "International Airport", "Zone 4", "METRO")
            ));
        }

        if (routeRepository.count() == 0) {
            routeRepository.saveAll(List.of(
                    new RouteEntity("R1", "M1", "Blue Metro Line", "METRO", List.of("S1", "S2", "S4"), 6, 3),
                    new RouteEntity("R2", "M2", "Airport Express", "METRO", List.of("S1", "S6"), 15, 10),
                    new RouteEntity("R3", "B10", "Crosstown Shuttle", "BUS", List.of("S2", "S3", "S5"), 12, 5),
                    new RouteEntity("R4", "B20", "Eastside Express", "BUS", List.of("S4", "S3", "S6"), 10, 12)
            ));
        }
    }
}
