package com.routewise.entity;

import com.routewise.model.AlertStatus;
import com.routewise.model.ServiceAlert;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Database table mapping for an active service alert on a transit route.
 */
@Entity
@Table(name = "service_alerts")
public class ServiceAlertEntity {

    @Id
    @Column(name = "route_id", length = 32)
    private String routeId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", insertable = false, updatable = false)
    private RouteEntity route;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertStatus status;

    private int delayMinutes;

    @Column(nullable = false)
    private String reason;

    protected ServiceAlertEntity() {
    }

    public ServiceAlertEntity(String routeId, AlertStatus status, int delayMinutes, String reason) {
        this.routeId = routeId;
        this.status = status;
        this.delayMinutes = delayMinutes;
        this.reason = reason;
    }

    public String getRouteId() {
        return routeId;
    }

    public AlertStatus getStatus() {
        return status;
    }

    public int getDelayMinutes() {
        return delayMinutes;
    }

    public String getReason() {
        return reason;
    }

    public ServiceAlert toModel() {
        return new ServiceAlert(routeId, status, delayMinutes, reason);
    }
}
