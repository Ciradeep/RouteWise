package com.routewise.repository;

import com.routewise.entity.RouteDepartureEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Data access repository for route departure timetables.
 */
public interface RouteDepartureRepository extends JpaRepository<RouteDepartureEntity, Long> {

    List<RouteDepartureEntity> findByRouteIdOrderByDirectionAscDepartureTimeAsc(String routeId);

    List<RouteDepartureEntity> findByRouteIdAndDirectionOrderByDepartureTimeAsc(String routeId, String direction);
}
