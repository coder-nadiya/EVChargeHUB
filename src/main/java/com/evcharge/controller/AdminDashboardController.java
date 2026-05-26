package com.evcharge.controller;

import com.evcharge.model.*;
import com.evcharge.repository.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class AdminDashboardController {

    @Autowired private CustomerRepository customerRepository;
    @Autowired private AdminRepository adminRepository;
    @Autowired private StationManagerRepository stationManagerRepository;
    @Autowired private StationRepository stationRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private ChargingSlotRepository chargingSlotRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private FeedbackRepository feedbackRepository;
    @Autowired private ReportRepository reportRepository;
    @Autowired private ConfigurableApplicationContext springContext;

    private static Admin currentAdmin;

    public static void setCurrentAdmin(Admin admin) {
        currentAdmin = admin;
    }

    // ==================== FXML Components ====================
    
    @FXML private Label adminNameLabel;
    @FXML private TextField userSearchField;
    @FXML private ComboBox<String> userRoleFilter;
    @FXML private TableView<UserRow> userTable;
    @FXML private TableColumn<UserRow, String> userIdCol;
    @FXML private TableColumn<UserRow, String> userNameCol;
    @FXML private TableColumn<UserRow, String> userEmailCol;
    @FXML private TableColumn<UserRow, String> userRoleCol;
    @FXML private TableColumn<UserRow, String> userAssignedStationCol;
    @FXML private TableColumn<UserRow, String> userJoinedCol;
    @FXML private Label userActionStatus;

    @FXML private TextField stationSearchField;
    @FXML private TableView<ChargingStation> stationTable;
    @FXML private TableColumn<ChargingStation, String> stationIdCol;
    @FXML private TableColumn<ChargingStation, String> stationNameCol;
    @FXML private TableColumn<ChargingStation, String> stationLocCol;
    @FXML private TableColumn<ChargingStation, String> stationSlotCol;
    @FXML private TableColumn<ChargingStation, String> stationOpsCol;
    @FXML private TableColumn<ChargingStation, String> stationManagerCol;
    @FXML private TextField newStationName;
    @FXML private TextField newStationLocation;
    @FXML private TextField newStationSlots;
    @FXML private Label stationNameError;
    @FXML private Label stationLocationError;
    @FXML private Label stationSlotsError;
    @FXML private Label stationActionStatus;

    @FXML private TextField bookingSearchField;
    @FXML private TableView<Booking> bookingTable;
    @FXML private TableColumn<Booking, String> bookingIdCol;
    @FXML private TableColumn<Booking, String> bookingCustomerCol;
    @FXML private TableColumn<Booking, String> bookingStationCol;
    @FXML private TableColumn<Booking, String> bookingSlotCol;
    @FXML private TableColumn<Booking, String> bookingDateCol;
    @FXML private TableColumn<Booking, String> bookingStartCol;
    @FXML private TableColumn<Booking, String> bookingEndCol;
    @FXML private TableColumn<Booking, String> bookingCostCol;
    @FXML private TableColumn<Booking, String> bookingStatusCol;

    @FXML private Label totalCustomersLabel;
    @FXML private Label totalBookingsLabel;
    @FXML private Label totalRevenueLabel;
    @FXML private Label totalStationsLabel;
    @FXML private Label avgRatingLabel;
    @FXML private Label reportStatus;
    @FXML private ComboBox<String> reportPeriodCombo;
    @FXML private TextArea reportDisplayArea;
    @FXML private TableView<Feedback> feedbackTable;
    @FXML private TableColumn<Feedback, String> feedbackCustomerCol;
    @FXML private TableColumn<Feedback, String> feedbackStationCol;
    @FXML private TableColumn<Feedback, Integer> feedbackRatingCol;
    @FXML private TableColumn<Feedback, String> feedbackMessageCol;
    @FXML private TableColumn<Feedback, String> feedbackDateCol;

    // ==================== Inner Classes ====================
    
    public static class UserRow {
        private final String id, name, email, role, joined, assignedStation;
        
        public UserRow(String id, String name, String email, String role, String joined, String assignedStation) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.role = role;
            this.joined = joined;
            this.assignedStation = assignedStation;
        }
        
        public String getId() { return id; }
        public String getName() { return name; }
        public String getEmail() { return email; }
        public String getRole() { return role; }
        public String getJoined() { return joined; }
        public String getAssignedStation() { return assignedStation; }
    }
    
    private static class ReportData {
        private int totalBookings;
        private double totalRevenue;
        private int totalCustomers;
        private int activeStations;
        private int completedBookings;
        private int cancelledBookings;
        private double totalPowerUsed;
        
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
        public double getTotalPowerUsed() { return totalPowerUsed; }
        public void setTotalPowerUsed(double totalPowerUsed) { this.totalPowerUsed = totalPowerUsed; }
    }

    // ==================== Initialization ====================
    
    @FXML
    public void initialize() {
        System.out.println("AdminDashboardController initializing...");
        
        setupUserTable();
        setupStationTable();
        setupBookingTable();
        setupFeedbackTable();
        
        refreshAllData();
        
        userRoleFilter.setItems(FXCollections.observableArrayList("All", "Customer", "Station Manager", "Admin"));
        userRoleFilter.getSelectionModel().selectFirst();
        
        reportPeriodCombo.setItems(FXCollections.observableArrayList("DAILY", "WEEKLY", "MONTHLY", "YEARLY"));
        reportPeriodCombo.getSelectionModel().selectFirst();
        
        adminNameLabel.setText(currentAdmin != null ? currentAdmin.getEmail() : "Admin");
        
        System.out.println("AdminDashboardController initialized.");
    }

    private void setupUserTable() {
        userIdCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getId()));
        userNameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        userEmailCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmail()));
        userRoleCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRole()));
        userAssignedStationCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAssignedStation()));
        userJoinedCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getJoined()));
    }

    private void setupStationTable() {
        stationIdCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getStationId())));
        stationNameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        stationLocCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getLocation()));
        stationSlotCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getTotalSlots())));
        stationOpsCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isOperational() ? "Yes" : "No"));
        stationManagerCol.setCellValueFactory(d -> {
            if (d.getValue().getManager() != null) {
                return new SimpleStringProperty(d.getValue().getManager().getName());
            }
            return new SimpleStringProperty("—");
        });
    }

    private void setupBookingTable() {
        bookingIdCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getBookingId())));
        bookingCustomerCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCustomer() != null ? d.getValue().getCustomer().getName() : "—"));
        bookingStationCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getStation() != null ? d.getValue().getStation().getName() : "—"));
        bookingSlotCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getSlot() != null ? String.valueOf(d.getValue().getSlot().getSlotId()) : "—"));
        bookingDateCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getBookingDate() != null ? d.getValue().getBookingDate().toString() : "—"));
        bookingStartCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getStarttime() != null ? d.getValue().getStarttime().toString() : "—"));
        bookingEndCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEndtime() != null ? d.getValue().getEndtime().toString() : "—"));
        bookingCostCol.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("₹%.2f", d.getValue().getTotalcost())));
        bookingStatusCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getStatus() != null ? d.getValue().getStatus().toString() : "—"));
    }

    private void setupFeedbackTable() {
        feedbackCustomerCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCustomerName()));
        feedbackStationCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStationName()));
        feedbackRatingCol.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getRating()).asObject());
        feedbackMessageCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMessage()));
        feedbackDateCol.setCellValueFactory(d -> {
            if (d.getValue().getFeedbackDate() != null) {
                return new SimpleStringProperty(formatDate(d.getValue().getFeedbackDate()));
            }
            return new SimpleStringProperty("—");
        });
        
        feedbackRatingCol.setCellFactory(col -> new TableCell<Feedback, Integer>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String stars = "★".repeat(item) + "☆".repeat(5 - item);
                    setText(stars + " (" + item + ")");
                    setStyle("-fx-text-fill: #f39c12; -fx-font-weight: bold;");
                }
            }
        });
    }

    // ==================== Refresh Methods ====================
    
    private void refreshAllData() {
        Platform.runLater(() -> {
            loadAllUsers();
            loadAllStations();
            loadAllBookings();
            loadReportStats();
            loadAllFeedback();
        });
    }

    @FXML
    public void loadAllUsers() {
        System.out.println("loadAllUsers() called - refreshing user table");
        
        try {
            List<UserRow> rows = new ArrayList<>();
            
            customerRepository.findAll().forEach(c -> rows.add(new UserRow(
                    String.valueOf(c.getCustId()), 
                    c.getName(), 
                    c.getEmail(), 
                    "Customer",
                    c.getRegistrationDate() != null ? c.getRegistrationDate().toString() : "—",
                    "—")));
            
            stationManagerRepository.findAll().forEach(m -> {
                String assignedStation = "—";
                if (m.getAssignedStation() != null) {
                    assignedStation = m.getAssignedStation().getName();
                }
                rows.add(new UserRow(
                        String.valueOf(m.getManagerId()), 
                        m.getName(), 
                        m.getEmail(), 
                        "Station Manager", 
                        "—",
                        assignedStation));
            });
            
            adminRepository.findAll().forEach(a -> rows.add(new UserRow(
                    String.valueOf(a.getAdminId()), 
                    "Admin", 
                    a.getEmail(), 
                    "Admin",
                    a.getLastLogin() != null ? a.getLastLogin().toString() : "—",
                    "—")));
            
            userTable.setItems(FXCollections.observableArrayList(rows));
            userTable.refresh();
            
            System.out.println("Users loaded: " + rows.size());
            showStatus(userActionStatus, "✓ Users refreshed (" + rows.size() + " users)", true);
            
        } catch (Exception e) {
            e.printStackTrace();
            showStatus(userActionStatus, "⚠ Failed to refresh: " + e.getMessage(), false);
        }
    }

    @FXML
    public void loadAllStations() {
        System.out.println("loadAllStations() called - refreshing station table");
        
        try {
            List<ChargingStation> stations = stationRepository.findAllWithSlots();
            stationTable.setItems(FXCollections.observableArrayList(stations));
            stationTable.refresh();
            
            showStatus(stationActionStatus, "✓ Stations refreshed (" + stations.size() + " stations)", true);
        } catch (Exception e) {
            e.printStackTrace();
            showStatus(stationActionStatus, "⚠ Failed to refresh stations: " + e.getMessage(), false);
        }
    }

    @FXML
    public void loadAllBookings() {
        System.out.println("loadAllBookings() called - refreshing bookings table");
        
        try {
            List<Booking> bookings = bookingRepository.findAllWithDetails();
            bookingTable.setItems(FXCollections.observableArrayList(bookings));
            bookingTable.refresh();
            
            showStatus(reportStatus, "✓ Bookings refreshed (" + bookings.size() + " bookings)", true);
        } catch (Exception e) {
            e.printStackTrace();
            showStatus(reportStatus, "⚠ Failed to refresh bookings: " + e.getMessage(), false);
        }
    }

    @FXML
    public void loadAllFeedback() {
        try {
            List<Feedback> feedbacks = feedbackRepository.findAll();
            feedbackTable.setItems(FXCollections.observableArrayList(feedbacks));
            feedbackTable.refresh();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void loadReportStats() {
        try {
            long customers = customerRepository.count();
            long bookings = bookingRepository.count();
            long stations = stationRepository.count();
            double revenue = bookingRepository.findAll().stream()
                    .mapToDouble(Booking::getTotalcost)
                    .sum();
            
            double avgRating = feedbackRepository.findAll().stream()
                    .mapToInt(Feedback::getRating)
                    .average()
                    .orElse(0);
            
            totalCustomersLabel.setText(String.valueOf(customers));
            totalBookingsLabel.setText(String.valueOf(bookings));
            totalRevenueLabel.setText(String.format("₹%.0f", revenue));
            totalStationsLabel.setText(String.valueOf(stations));
            avgRatingLabel.setText(String.format("%.1f ★", avgRating));
            
            showStatus(reportStatus, "✓ Stats refreshed.", true);
        } catch (Exception e) {
            e.printStackTrace();
            showStatus(reportStatus, "⚠ Failed to refresh stats: " + e.getMessage(), false);
        }
    }

    // ==================== User Management ====================
    
    @FXML
    public void handleUserSearch() {
        String query = userSearchField.getText().trim().toLowerCase();
        String role = userRoleFilter.getValue();
        
        List<UserRow> filtered = userTable.getItems().stream()
                .filter(u -> (query.isEmpty() || u.getEmail().toLowerCase().contains(query) || u.getName().toLowerCase().contains(query)))
                .filter(u -> (role == null || role.equals("All") || u.getRole().equals(role)))
                .collect(Collectors.toList());
        
        userTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    public void handleDeleteUser() {
        UserRow selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) { 
            showStatus(userActionStatus, "⚠ Please select a user to delete.", false); 
            return; 
        }
        
        if (selected.getRole().equals("Admin")) { 
            showStatus(userActionStatus, "⚠ Cannot delete Admin account.", false); 
            return; 
        }
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete User");
        confirm.setHeaderText("Delete " + selected.getEmail() + "?");
        confirm.setContentText("All associated data will be removed permanently.");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                try {
                    if (selected.getRole().equals("Customer")) {
                        customerRepository.findByEmail(selected.getEmail()).ifPresent(customerRepository::delete);
                    } else if (selected.getRole().equals("Station Manager")) {
                        // When deleting a station manager, also free up their assigned station
                        stationManagerRepository.findByEmail(selected.getEmail()).ifPresent(manager -> {
                            if (manager.getAssignedStation() != null) {
                                ChargingStation station = manager.getAssignedStation();
                                station.setManager(null);
                                stationRepository.save(station);
                            }
                            stationManagerRepository.delete(manager);
                        });
                    }
                    refreshAllData();
                    showStatus(userActionStatus, "✓ User deleted successfully.", true);
                } catch (Exception e) { 
                    showStatus(userActionStatus, "⚠ Failed: " + e.getMessage(), false);
                    e.printStackTrace();
                }
            }
        });
    }

    @FXML
    public void handleAssignStation() {
        UserRow selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null || !selected.getRole().equals("Station Manager")) {
            showStatus(userActionStatus, "⚠ Please select a Station Manager to assign a station.", false);
            return;
        }
        
        StationManager manager = stationManagerRepository.findByEmail(selected.getEmail()).orElse(null);
        if (manager == null) {
            showStatus(userActionStatus, "⚠ Manager not found.", false);
            return;
        }
        
        // Check if manager already has a station
        if (manager.getAssignedStation() != null) {
            showStatus(userActionStatus, "⚠ This manager already has a station assigned (" + manager.getAssignedStation().getName() + "). Please delete their current station first.", false);
            return;
        }
        
        // Get only stations that are not assigned to any manager
        List<ChargingStation> availableStations = stationRepository.findAll().stream()
                .filter(s -> s.getManager() == null)
                .collect(Collectors.toList());
        
        if (availableStations.isEmpty()) {
            showStatus(userActionStatus, "⚠ No available stations to assign. All stations are already assigned.", false);
            return;
        }
        
        ChoiceDialog<ChargingStation> dialog = new ChoiceDialog<>(null, availableStations);
        dialog.setTitle("Assign Station");
        dialog.setHeaderText("Assign a station to " + manager.getName());
        dialog.setContentText("Select Station:");
        
        Optional<ChargingStation> result = dialog.showAndWait();
        result.ifPresent(station -> {
            manager.setAssignedStation(station);
            stationManagerRepository.save(manager);
            refreshAllData();
            showStatus(userActionStatus, "✓ Station '" + station.getName() + "' assigned to " + manager.getName(), true);
        });
    }

    // ==================== Station Management ====================
    
    @FXML
    public void handleStationSearch() {
        String query = stationSearchField.getText().trim().toLowerCase();
        if (query.isEmpty()) { 
            loadAllStations(); 
            return; 
        }
        
        List<ChargingStation> filtered = stationRepository.findAll().stream()
                .filter(s -> s.getName().toLowerCase().contains(query) || s.getLocation().toLowerCase().contains(query))
                .collect(Collectors.toList());
        stationTable.setItems(FXCollections.observableArrayList(filtered));
    }

    private StationManager selectStationManager() {
        // Only get managers who don't have a station assigned
        List<StationManager> managers = stationManagerRepository.findAll().stream()
                .filter(m -> m.getAssignedStation() == null)
                .collect(Collectors.toList());
        
        if (managers.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("No Managers Available");
            alert.setHeaderText("No Station Managers Available");
            alert.setContentText("All station managers already have a station assigned.\n" +
                                "Please delete a station from a manager first or add a new manager.");
            alert.showAndWait();
            return null;
        }
        
        ChoiceDialog<StationManager> dialog = new ChoiceDialog<>(managers.get(0), managers);
        dialog.setTitle("Select Manager");
        dialog.setHeaderText("Assign this station to a Station Manager");
        dialog.setContentText("Select Manager (only managers without a station are shown):");
        
        Optional<StationManager> result = dialog.showAndWait();
        return result.orElse(null);
    }

    @FXML
    public void handleAddStation() {
        hideLabel(stationNameError);
        hideLabel(stationLocationError);
        hideLabel(stationSlotsError);
        hideLabel(stationActionStatus);
        
        String name = newStationName.getText().trim();
        String location = newStationLocation.getText().trim();
        String slotsStr = newStationSlots.getText().trim();
        
        boolean valid = true;
        
        if (name.isEmpty()) {
            showLabel(stationNameError, "⚠ Station name is required.");
            newStationName.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
            valid = false;
        } else {
            newStationName.setStyle("");
        }
        
        if (location.isEmpty()) {
            showLabel(stationLocationError, "⚠ Location is required.");
            newStationLocation.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
            valid = false;
        } else {
            newStationLocation.setStyle("");
        }
        
        int slots = 0;
        if (slotsStr.isEmpty()) {
            showLabel(stationSlotsError, "⚠ Total slots is required.");
            newStationSlots.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
            valid = false;
        } else {
            try {
                slots = Integer.parseInt(slotsStr);
                if (slots <= 0) throw new NumberFormatException();
                newStationSlots.setStyle("");
            } catch (NumberFormatException e) {
                showLabel(stationSlotsError, "⚠ Enter a valid positive number.");
                newStationSlots.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
                valid = false;
            }
        }
        
        if (!valid) return;
        
        // Select manager for the station (only those without a station)
        StationManager selectedManager = selectStationManager();
        if (selectedManager == null) {
            showStatus(stationActionStatus, "⚠ Station not added. Please select a manager who doesn't have a station.", false);
            return;
        }
        
        try {
            ChargingStation station = new ChargingStation();
            station.setName(name);
            station.setLocation(location);
            station.setTotalSlots(slots);
            station.setOperational(true);
            station.setManager(selectedManager);
            
            station = stationRepository.save(station);
            
            // Update manager's assigned station
            selectedManager.setAssignedStation(station);
            stationManagerRepository.save(selectedManager);
            
            // Create default charging slots
            List<ChargingSlot> slotsList = new ArrayList<>();
            for (int i = 1; i <= slots; i++) {
                ChargingSlot slot = new ChargingSlot();
                slot.setChargeType("Type " + i);
                slot.setStatus(true);
                slot.setRatePerKwh(10.0);
                slot.setStation(station);
                slotsList.add(slot);
            }
            chargingSlotRepository.saveAll(slotsList);
            
            // Clear form
            newStationName.clear();
            newStationLocation.clear();
            newStationSlots.clear();
            newStationName.setStyle("");
            newStationLocation.setStyle("");
            newStationSlots.setStyle("");
            
            // Refresh all data
            refreshAllData();
            
            showStatus(stationActionStatus, "✓ Station added with " + slots + " slots and assigned to " + selectedManager.getName(), true);
            
        } catch (Exception e) {
            showStatus(stationActionStatus, "⚠ Failed to add station: " + e.getMessage(), false);
            e.printStackTrace();
        }
    }
    
    @FXML
    public void handleDeleteStation() {
        ChargingStation selected = stationTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus(stationActionStatus, "⚠ Select a station to delete.", false);
            return;
        }
        
        String managerName = selected.getManager() != null ? selected.getManager().getName() : "none";
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Station");
        confirm.setHeaderText("Delete station \"" + selected.getName() + "\"?");
        confirm.setContentText("This will permanently delete the station and all its slots and bookings.\n" +
                              "Assigned manager: " + managerName + "\n" +
                              "The station manager will become free to get a new station.");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                try {
                    // Clear manager's assigned station reference
                    if (selected.getManager() != null) {
                        StationManager manager = selected.getManager();
                        manager.setAssignedStation(null);
                        stationManagerRepository.save(manager);
                    }
                    stationRepository.delete(selected);
                    refreshAllData();
                    showStatus(stationActionStatus, "✓ Station deleted successfully. Manager is now free.", true);
                } catch (Exception e) {
                    showStatus(stationActionStatus, "⚠ Delete failed: " + e.getMessage(), false);
                }
            }
        });
    }

    // ==================== Booking Management ====================
    
    @FXML
    public void handleBookingSearch() {
        String query = bookingSearchField.getText().trim().toLowerCase();
        if (query.isEmpty()) { 
            loadAllBookings(); 
            return; 
        }
        
        List<Booking> filtered = bookingRepository.findAllWithDetails().stream()
                .filter(b -> (b.getCustomer() != null && b.getCustomer().getName().toLowerCase().contains(query)) ||
                            (b.getStation() != null && b.getStation().getName().toLowerCase().contains(query)))
                .collect(Collectors.toList());
        bookingTable.setItems(FXCollections.observableArrayList(filtered));
    }

    // ==================== Reports ====================
    
    @FXML
    public void handleViewFeedback() {
        loadAllFeedback();
        showStatus(reportStatus, "✓ Feedback list refreshed.", true);
    }

    @FXML
    public void handleGenerateReport() {
        String period = reportPeriodCombo.getValue();
        
        try {
            ReportData data = calculateReportData(period);
            
            Report report = new Report(period, String.format("%.2f", data.getTotalPowerUsed()) + " kWh", currentAdmin);
            report.setTotalBookings(data.getTotalBookings());
            report.setTotalRevenue(data.getTotalRevenue());
            report.setTotalCustomers(data.getTotalCustomers());
            report.setActiveStations(data.getActiveStations());
            report.setCompletedBookings(data.getCompletedBookings());
            report.setCancelledBookings(data.getCancelledBookings());
            
            reportRepository.save(report);
            
            displayReport(report, data);
            showStatus(reportStatus, "✓ Report generated successfully!", true);
            
        } catch (Exception e) {
            showStatus(reportStatus, "⚠ Failed to generate report: " + e.getMessage(), false);
            e.printStackTrace();
        }
    }

    private ReportData calculateReportData(String period) {
        ReportData data = new ReportData();
        
        Date startDate = getStartDateForPeriod(period);
        Date endDate = new Date();
        
        List<Booking> bookings = bookingRepository.findAll().stream()
                .filter(b -> b.getCreateAt() != null && 
                            !b.getCreateAt().before(startDate) && 
                            !b.getCreateAt().after(endDate))
                .collect(Collectors.toList());
        
        data.setTotalBookings(bookings.size());
        data.setTotalRevenue(bookings.stream().mapToDouble(Booking::getTotalcost).sum());
        data.setCompletedBookings((int) bookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).count());
        data.setCancelledBookings((int) bookings.stream().filter(b -> b.getStatus() == BookingStatus.CANCELLED).count());
        data.setTotalCustomers((int) customerRepository.count());
        data.setActiveStations((int) stationRepository.findAll().stream().filter(ChargingStation::isOperational).count());
        
        double totalPower = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .mapToDouble(Booking::getTotalKwh)
                .sum();
        data.setTotalPowerUsed(totalPower);
        
        return data;
    }

    private Date getStartDateForPeriod(String period) {
        Calendar cal = Calendar.getInstance();
        switch (period) {
            case "DAILY":
                cal.add(Calendar.DAY_OF_MONTH, -1);
                break;
            case "WEEKLY":
                cal.add(Calendar.WEEK_OF_YEAR, -1);
                break;
            case "MONTHLY":
                cal.add(Calendar.MONTH, -1);
                break;
            case "YEARLY":
                cal.add(Calendar.YEAR, -1);
                break;
        }
        return cal.getTime();
    }

    private void displayReport(Report report, ReportData data) {
        StringBuilder sb = new StringBuilder();
        sb.append("========== EV CHARGE HUB SYSTEM REPORT ==========\n\n");
        sb.append("Report ID: ").append(report.getReportId()).append("\n");
        sb.append("Period: ").append(report.getPeriod()).append("\n");
        sb.append("Generated At: ").append(formatDate(report.getGeneratedAt())).append("\n");
        sb.append("\n==================================================\n\n");
        
        sb.append("📊 SYSTEM STATISTICS\n");
        sb.append("-------------------------------------------\n");
        sb.append("Total Customers: ").append(data.getTotalCustomers()).append("\n");
        sb.append("Active Stations: ").append(data.getActiveStations()).append("\n");
        sb.append("\n📈 BOOKING STATISTICS\n");
        sb.append("-------------------------------------------\n");
        sb.append("Total Bookings: ").append(data.getTotalBookings()).append("\n");
        sb.append("Completed Bookings: ").append(data.getCompletedBookings()).append("\n");
        sb.append("Cancelled Bookings: ").append(data.getCancelledBookings()).append("\n");
        sb.append("Total Revenue: ₹").append(String.format("%.2f", data.getTotalRevenue())).append("\n");
        sb.append("Total Power Used: ").append(String.format("%.2f", data.getTotalPowerUsed())).append(" kWh\n");
        
        if (data.getTotalBookings() > 0) {
            double completionRate = (data.getCompletedBookings() * 100.0) / data.getTotalBookings();
            double avgRevenue = data.getTotalRevenue() / data.getTotalBookings();
            sb.append("Completion Rate: ").append(String.format("%.1f", completionRate)).append("%\n");
            sb.append("Average Revenue/Booking: ₹").append(String.format("%.2f", avgRevenue)).append("\n");
        }
        
        reportDisplayArea.setText(sb.toString());
    }

    // ==================== Logout ====================
    
    @FXML
    public void handleLogout() {
        currentAdmin = null;
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/login.fxml"));
            loader.setControllerFactory(springContext::getBean);
            Parent root = loader.load();
            Stage stage = (Stage) adminNameLabel.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("EV Charge Hub Login");
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ==================== Helper Methods ====================
    
    private String formatDate(Date date) {
        if (date == null) return "—";
        SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy HH:mm");
        return sdf.format(date);
    }
    
    private void showStatus(Label label, String msg, boolean success) {
        label.setText(msg);
        label.setStyle(success 
            ? "-fx-text-fill: #27ae60; -fx-font-size: 12px; -fx-padding: 4 0 0 0;" 
            : "-fx-text-fill: #e74c3c; -fx-font-size: 12px; -fx-padding: 4 0 0 0;");
        label.setVisible(true);
        label.setManaged(true);
        
        new Thread(() -> {
            try { Thread.sleep(3000); } catch (InterruptedException e) {}
            Platform.runLater(() -> {
                label.setVisible(false);
                label.setManaged(false);
            });
        }).start();
    }
    
    private void showLabel(Label label, String msg) {
        label.setText(msg);
        label.setVisible(true);
        label.setManaged(true);
    }
    
    private void hideLabel(Label label) {
        label.setVisible(false);
        label.setManaged(false);
    }
}