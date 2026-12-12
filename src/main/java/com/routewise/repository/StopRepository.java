package com.routewise.repository;

import com.routewise.entity.StopEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Data access repository for public transport stops.
 */
public interface StopRepository extends JpaRepository<StopEntity, String> {

    List<StopEntity> findAllByOrderByIdAsc();
}
