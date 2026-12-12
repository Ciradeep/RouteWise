package com.routewise.repository;

import com.routewise.entity.RouteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Data access repository for transit routes.
 */
public interface RouteRepository extends JpaRepository<RouteEntity, String> {

    List<RouteEntity> findAllByOrderByIdAsc();
}
