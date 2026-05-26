package com.evcharge.model;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "charging_station")
public class ChargingStation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int stationId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String location;

    private int totalSlots;

    @Column(name = "is_operational", columnDefinition = "TINYINT(1)")
    private boolean isOperational;

    @OneToOne(mappedBy = "assignedStation")
    private StationManager manager;

    @OneToMany(mappedBy = "station", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<ChargingSlot> chargingSlots;

    // Constructors
    public ChargingStation() {}

    public ChargingStation(String name, String location, int totalSlots, boolean isOperational) {
        this.name = name;
        this.location = location;
        this.totalSlots = totalSlots;
        this.isOperational = isOperational;
    }

    // Getters and Setters
    public int getStationId() {
        return stationId;
    }

    public void setStationId(int stationId) {
        this.stationId = stationId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getTotalSlots() {
        return totalSlots;
    }

    public void setTotalSlots(int totalSlots) {
        this.totalSlots = totalSlots;
    }

    public boolean isOperational() {
        return isOperational;
    }

    public void setOperational(boolean operational) {
        isOperational = operational;
    }

    public StationManager getManager() {
        return manager;
    }

    public void setManager(StationManager manager) {
        this.manager = manager;
    }

    public List<ChargingSlot> getChargingSlots() {
        return chargingSlots;
    }

    public void setChargingSlots(List<ChargingSlot> chargingSlots) {
        this.chargingSlots = chargingSlots;
    }

    @Override
    public String toString() {
        return name + " - " + location + (isOperational ? " (Open)" : " (Under Construction)");
    }
}