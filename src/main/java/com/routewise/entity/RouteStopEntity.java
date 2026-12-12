package com.routewise.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Join entity linking a route to an ordered stop and segment travel time.
 */
@Entity
@Table(name = "route_stops")
public class RouteStopEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private RouteEntity route;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "stop_id", nullable = false)
    private StopEntity stop;

    @Column(nullable = false)
    private int stopOrder;

    @Column(nullable = false)
    private int minutesFromPrevious;

    protected RouteStopEntity() {
    }

    public RouteStopEntity(RouteEntity route, StopEntity stop, int stopOrder, int minutesFromPrevious) {
        this.route = route;
        this.stop = stop;
        this.stopOrder = stopOrder;
        this.minutesFromPrevious = minutesFromPrevious;
    }

    public Long getId() {
        return id;
    }

    public RouteEntity getRoute() {
        return route;
    }

    public StopEntity getStop() {
        return stop;
    }

    public int getStopOrder() {
        return stopOrder;
    }

    public int getMinutesFromPrevious() {
        return minutesFromPrevious;
    }
}
