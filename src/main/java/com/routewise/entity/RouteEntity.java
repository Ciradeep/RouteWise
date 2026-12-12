package com.routewise.entity;

import com.routewise.model.Route;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * Database table mapping for a transit route and its ordered stops and departures.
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

    @OneToMany(mappedBy = "route", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("stopOrder ASC")
    private List<RouteStopEntity> stops = new ArrayList<>();

    private int frequencyMinutes;

    private int minutesPerStop;

    @Column(nullable = false)
    private String operator;

    @Column(nullable = false)
    private String dataSource;

    @Column(nullable = false)
    private boolean routeVerified;

    @Column(nullable = false)
    private boolean scheduleVerified;

    @Column(nullable = false, length = 500)
    private String scheduleNote;

    protected RouteEntity() {
    }

    public RouteEntity(
            String id,
            String code,
            String name,
            String mode,
            int frequencyMinutes,
            int minutesPerStop,
            String operator,
            String dataSource,
            boolean routeVerified,
            boolean scheduleVerified,
            String scheduleNote
    ) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.mode = mode;
        this.frequencyMinutes = frequencyMinutes;
        this.minutesPerStop = minutesPerStop;
        this.operator = operator;
        this.dataSource = dataSource;
        this.routeVerified = routeVerified;
        this.scheduleVerified = scheduleVerified;
        this.scheduleNote = scheduleNote;
    }

    public void addStop(StopEntity stop, int stopOrder, int minutesFromPrevious) {
        stops.add(new RouteStopEntity(this, stop, stopOrder, minutesFromPrevious));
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

    public List<RouteStopEntity> getStops() {
        return stops;
    }

    public List<String> getStopIds() {
        return stops.stream().map(rs -> rs.getStop().getId()).toList();
    }

    public int getFrequencyMinutes() {
        return frequencyMinutes;
    }

    public int getMinutesPerStop() {
        return minutesPerStop;
    }

    public String getOperator() {
        return operator;
    }

    public String getDataSource() {
        return dataSource;
    }

    public boolean isRouteVerified() {
        return routeVerified;
    }

    public boolean isScheduleVerified() {
        return scheduleVerified;
    }

    public String getScheduleNote() {
        return scheduleNote;
    }

    public Route toModel() {
        return new Route(
                id,
                code,
                name,
                mode,
                getStopIds(),
                frequencyMinutes,
                minutesPerStop,
                operator,
                dataSource,
                routeVerified,
                scheduleVerified,
                scheduleNote
        );
    }
}
