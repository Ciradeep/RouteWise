package com.routewise.entity;

import com.routewise.model.RouteDeparture;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalTime;

/**
 * Database table mapping for scheduled terminal departures of a transit route.
 */
@Entity
@Table(name = "route_departures")
public class RouteDepartureEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private RouteEntity route;

    @Column(nullable = false, length = 16)
    private String direction;

    @Column(nullable = false)
    private LocalTime departureTime;

    @Column(nullable = false)
    private boolean verified;

    protected RouteDepartureEntity() {
    }

    public RouteDepartureEntity(RouteEntity route, String direction, LocalTime departureTime, boolean verified) {
        this.route = route;
        this.direction = direction;
        this.departureTime = departureTime;
        this.verified = verified;
    }

    public Long getId() {
        return id;
    }

    public RouteEntity getRoute() {
        return route;
    }

    public String getDirection() {
        return direction;
    }

    public LocalTime getDepartureTime() {
        return departureTime;
    }

    public boolean isVerified() {
        return verified;
    }

    public RouteDeparture toModel() {
        return new RouteDeparture(id, route.getId(), direction, departureTime.toString(), verified);
    }
}
