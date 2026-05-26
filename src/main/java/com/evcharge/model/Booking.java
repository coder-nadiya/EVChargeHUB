package com.evcharge.model;

import jakarta.persistence.*;
import java.sql.Time;
import java.util.Date;

@Entity
@Table(name = "booking")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int bookingId;

    @Temporal(TemporalType.DATE)
    private Date bookingDate;

    private Time starttime;
    private Time endtime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    private double totalcost;

    private double powerKw;       // power rating of the slot (e.g., 7 kW)
    private double totalKwh;      // powerKw * duration in hours

    @Temporal(TemporalType.TIMESTAMP)
    private Date createAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cust_id")
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_id")
    private ChargingStation station;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "slot_id")
    private ChargingSlot slot;

    // Helper methods
    public void calculateCost(double ratePerKwh) {
        this.totalcost = this.totalKwh * ratePerKwh;
    }

    public boolean isActive() {
        return status == BookingStatus.CONFIRMED || status == BookingStatus.IN_PROGRESS;
    }

    public boolean isCancelled() {
        return status == BookingStatus.CANCELLED;
    }

    // Getters and Setters
    public int getBookingId() { return bookingId; }
    public void setBookingId(int bookingId) { this.bookingId = bookingId; }

    public Date getBookingDate() { return bookingDate; }
    public void setBookingDate(Date bookingDate) { this.bookingDate = bookingDate; }

    public Time getStarttime() { return starttime; }
    public void setStarttime(Time starttime) { this.starttime = starttime; }

    public Time getEndtime() { return endtime; }
    public void setEndtime(Time endtime) { this.endtime = endtime; }

    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }

    public double getTotalcost() { return totalcost; }
    public void setTotalcost(double totalcost) { this.totalcost = totalcost; }

    public double getPowerKw() { return powerKw; }
    public void setPowerKw(double powerKw) { this.powerKw = powerKw; }

    public double getTotalKwh() { return totalKwh; }
    public void setTotalKwh(double totalKwh) { this.totalKwh = totalKwh; }

    public Date getCreateAt() { return createAt; }
    public void setCreateAt(Date createAt) { this.createAt = createAt; }

    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }

    public ChargingStation getStation() { return station; }
    public void setStation(ChargingStation station) { this.station = station; }

    public ChargingSlot getSlot() { return slot; }
    public void setSlot(ChargingSlot slot) { this.slot = slot; }
}