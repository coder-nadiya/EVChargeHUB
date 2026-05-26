package com.evcharge.model;

import jakarta.persistence.*;

@Entity
@Table(name = "station_managers")
public class StationManager extends User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int managerId;

    private String name;

    @OneToOne
    @JoinColumn(name = "assigned_station")
    private ChargingStation assignedStation;

    // Constructors
    public StationManager() {}

    public StationManager(String name, String email, String password) {
        this.name = name;
        setEmail(email);
        setPassword(password);
    }

    // Getters and Setters
    public int getManagerId() {
        return managerId;
    }

    public void setManagerId(int managerId) {
        this.managerId = managerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ChargingStation getAssignedStation() {
        return assignedStation;
    }

    public void setAssignedStation(ChargingStation assignedStation) {
        this.assignedStation = assignedStation;
    }

    @Override
    public String toString() {
        return name + " (" + getEmail() + ")";
    }
}