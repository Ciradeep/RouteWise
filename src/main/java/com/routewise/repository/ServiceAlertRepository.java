package com.routewise.repository;

import com.routewise.entity.ServiceAlertEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Data access repository for active route alerts.
 */
public interface ServiceAlertRepository extends JpaRepository<ServiceAlertEntity, String> {

    List<ServiceAlertEntity> findAllByOrderByRouteIdAsc();
}
