package com.evcharge.model;

import jakarta.persistence.*;

@Entity
@Table(name = "charging_slot")
public class ChargingSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int slotId;

    @Column(nullable = false)
    private String chargeType;

    private boolean status; // true = available, false = occupied

    @Column(name = "rate_per_kwh", nullable = false)
    private double ratePerKwh;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_id", nullable = false)
    private ChargingStation station;

    // Getters and Setters
    public int getSlotId() { return slotId; }
    public void setSlotId(int slotId) { this.slotId = slotId; }

    public String getChargeType() { return chargeType; }
    public void setChargeType(String chargeType) { this.chargeType = chargeType; }

    public boolean isStatus() { return status; }
    public void setStatus(boolean status) { this.status = status; }

    public double getRatePerKwh() { return ratePerKwh; }
    public void setRatePerKwh(double ratePerKwh) { this.ratePerKwh = ratePerKwh; }

    public ChargingStation getStation() { return station; }
    public void setStation(ChargingStation station) { this.station = station; }
}