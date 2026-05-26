package com.evcharge.model;

import jakarta.persistence.*;
import java.util.Date;

@Entity
@Table(name = "report")
public class Report {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int reportId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "admin_id")
    private Admin generatedBy;

    private String period; // e.g. "DAILY", "WEEKLY", "MONTHLY", "YEARLY"

    private String totalPowerUsed; // Total power consumed in kWh

    @Temporal(TemporalType.TIMESTAMP)
    private Date generatedAt;

    // Additional fields for detailed reporting
    @Transient
    private int totalBookings;
    
    @Transient
    private double totalRevenue;
    
    @Transient
    private int totalCustomers;
    
    @Transient
    private int activeStations;
    
    @Transient
    private int completedBookings;
    
    @Transient
    private int cancelledBookings;

    // Constructors
    public Report() {}

    public Report(String period, String totalPowerUsed, Admin generatedBy) {
        this.period = period;
        this.totalPowerUsed = totalPowerUsed;
        this.generatedBy = generatedBy;
        this.generatedAt = new Date();
    }

    // Getters and Setters
    public int getReportId() { return reportId; }
    public void setReportId(int reportId) { this.reportId = reportId; }

    public Admin getGeneratedBy() { return generatedBy; }
    public void setGeneratedBy(Admin generatedBy) { this.generatedBy = generatedBy; }

    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }

    public String getTotalPowerUsed() { return totalPowerUsed; }
    public void setTotalPowerUsed(String totalPowerUsed) { this.totalPowerUsed = totalPowerUsed; }

    public Date getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(Date generatedAt) { this.generatedAt = generatedAt; }

    // Transient fields getters and setters
    public int getTotalBookings() { return totalBookings; }
    public void setTotalBookings(int totalBookings) { this.totalBookings = totalBookings; }

    public double getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(double totalRevenue) { this.totalRevenue = totalRevenue; }

    public int getTotalCustomers() { return totalCustomers; }
    public void setTotalCustomers(int totalCustomers) { this.totalCustomers = totalCustomers; }

    public int getActiveStations() { return activeStations; }
    public void setActiveStations(int activeStations) { this.activeStations = activeStations; }

    public int getCompletedBookings() { return completedBookings; }
    public void setCompletedBookings(int completedBookings) { this.completedBookings = completedBookings; }

    public int getCancelledBookings() { return cancelledBookings; }
    public void setCancelledBookings(int cancelledBookings) { this.cancelledBookings = cancelledBookings; }
}