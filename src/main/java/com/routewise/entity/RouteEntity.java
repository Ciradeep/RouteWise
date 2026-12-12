package com.routewise.entity;

import com.routewise.model.Route;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * Database table mapping for a transit route and its ordered stops.
 */
@Entity
@Table(name = "routes")
public class RouteEntity {

    @Id
    @Column(length = 32)
    private String id;

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String mode;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "route_stops", joinColumns = @JoinColumn(name = "route_id"))
    @OrderColumn(name = "stop_order")
    @Column(name = "stop_id", nullable = false)
    private List<String> stopIds = new ArrayList<>();

    private int frequencyMinutes;

    private int minutesPerStop;

    protected RouteEntity() {
    }

    public RouteEntity(
            String id,
            String code,
            String name,
            String mode,
            List<String> stopIds,
            int frequencyMinutes,
            int minutesPerStop
    ) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.mode = mode;
        this.stopIds = new ArrayList<>(stopIds);
        this.frequencyMinutes = frequencyMinutes;
        this.minutesPerStop = minutesPerStop;
    }

    public String getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getMode() {
        return mode;
    }

    public List<String> getStopIds() {
        return stopIds;
    }

    public int getFrequencyMinutes() {
        return frequencyMinutes;
    }

    public int getMinutesPerStop() {
        return minutesPerStop;
    }

    public Route toModel() {
        return new Route(id, code, name, mode, stopIds, frequencyMinutes, minutesPerStop);
    }
}
