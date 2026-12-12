package com.routewise.config;

import com.routewise.entity.RouteDepartureEntity;
import com.routewise.entity.RouteEntity;
import com.routewise.entity.StopEntity;
import com.routewise.repository.RouteDepartureRepository;
import com.routewise.repository.RouteRepository;
import com.routewise.repository.StopRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Loads the configured transit dataset (Coimbatore by default, or isolated demo data)
 * into the database when the tables are empty.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final StopRepository stopRepository;
    private final RouteRepository routeRepository;
    private final RouteDepartureRepository departureRepository;
    private final ObjectMapper objectMapper;
    private final String dataset;

    public DataInitializer(
            StopRepository stopRepository,
            RouteRepository routeRepository,
            RouteDepartureRepository departureRepository,
            ObjectMapper objectMapper,
            @Value("${routewise.dataset:coimbatore}") String dataset
    ) {
        this.stopRepository = stopRepository;
        this.routeRepository = routeRepository;
        this.departureRepository = departureRepository;
        this.objectMapper = objectMapper;
        this.dataset = dataset;
    }

    private record SeedDataset(
            String datasetName,
            List<SeedStop> stops,
            List<SeedRoute> routes
    ) {
    }

    private record SeedStop(
            String id,
            String name,
            String zone,
            String type,
            String dataSource,
            boolean verified
    ) {
    }

    private record SeedRoute(
            String id,
            String code,
            String name,
            String mode,
            String operator,
            String dataSource,
            boolean routeVerified,
            boolean scheduleVerified,
            String scheduleNote,
            int frequencyMinutes,
            int minutesPerStop,
            List<String> stopIds,
            List<String> outboundDepartures,
            List<String> returnDepartures
    ) {
    }

    @Override
    @Transactional
    public void run(String... args) throws IOException {
        if (stopRepository.count() > 0 || routeRepository.count() > 0) {
            return;
        }

        String resourcePath = "demo".equalsIgnoreCase(dataset)
                ? "data/demo-transit.json"
                : "data/coimbatore-transit.json";

        SeedDataset seed;
        try (InputStream stream = new ClassPathResource(resourcePath).getInputStream()) {
            seed = objectMapper.readValue(stream, SeedDataset.class);
        }

        List<StopEntity> savedStops = stopRepository.saveAll(
                seed.stops().stream()
                        .map(s -> new StopEntity(s.id(), s.name(), s.zone(), s.type(), s.dataSource(), s.verified()))
                        .toList()
        );
        Map<String, StopEntity> stopsById = savedStops.stream()
                .collect(Collectors.toMap(StopEntity::getId, Function.identity()));

        for (SeedRoute seedRoute : seed.routes()) {
            RouteEntity routeEntity = new RouteEntity(
                    seedRoute.id(),
                    seedRoute.code(),
                    seedRoute.name(),
                    seedRoute.mode(),
                    seedRoute.frequencyMinutes(),
                    seedRoute.minutesPerStop(),
                    seedRoute.operator(),
                    seedRoute.dataSource(),
                    seedRoute.routeVerified(),
                    seedRoute.scheduleVerified(),
                    seedRoute.scheduleNote()
            );

            List<String> stopIds = seedRoute.stopIds();
            for (int i = 0; i < stopIds.size(); i++) {
                StopEntity stop = stopsById.get(stopIds.get(i));
                if (stop == null) {
                    throw new IllegalStateException("Missing stop ID in seed dataset: " + stopIds.get(i));
                }
                int segmentMinutes = i == 0 ? 0 : seedRoute.minutesPerStop();
                routeEntity.addStop(stop, i, segmentMinutes);
            }

            RouteEntity savedRoute = routeRepository.save(routeEntity);
            saveDepartures(savedRoute, "OUTBOUND", seedRoute.outboundDepartures(), seedRoute.scheduleVerified());
            saveDepartures(savedRoute, "RETURN", seedRoute.returnDepartures(), seedRoute.scheduleVerified());
        }
    }

    private void saveDepartures(RouteEntity route, String direction, List<String> times, boolean verified) {
        if (times == null || times.isEmpty()) {
            return;
        }
        List<RouteDepartureEntity> entities = times.stream()
                .map(t -> new RouteDepartureEntity(route, direction, LocalTime.parse(t), verified))
                .toList();
        departureRepository.saveAll(entities);
    }
}
