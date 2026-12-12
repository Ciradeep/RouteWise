package com.routewise.entity;

import com.routewise.model.Stop;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Database table mapping for a public transport stop.
 */
@Entity
@Table(name = "stops")
public class StopEntity {

    @Id
    @Column(length = 32)
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String zone;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String dataSource;

    @Column(nullable = false)
    private boolean verified;

    protected StopEntity() {
    }

    public StopEntity(String id, String name, String zone, String type, String dataSource, boolean verified) {
        this.id = id;
        this.name = name;
        this.zone = zone;
        this.type = type;
        this.dataSource = dataSource;
        this.verified = verified;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getZone() {
        return zone;
    }

    public String getType() {
        return type;
    }

    public String getDataSource() {
        return dataSource;
    }

    public boolean isVerified() {
        return verified;
    }

    public Stop toModel() {
        return new Stop(id, name, zone, type, dataSource, verified);
    }
}
