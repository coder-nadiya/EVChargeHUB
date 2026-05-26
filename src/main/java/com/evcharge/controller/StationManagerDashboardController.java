package com.evcharge.controller;

import com.evcharge.model.*;
import com.evcharge.repository.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class StationManagerDashboardController {

    @Autowired private StationRepository stationRepository;
    @Autowired private StationManagerRepository stationManagerRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private ChargingSlotRepository chargingSlotRepository;
    @Autowired private CouponRepository couponRepository;
    @Autowired private ConfigurableApplicationContext springContext;

    private static StationManager currentManager;
    private ChargingStation assignedStation;
    private ChargingStation editingStation = null;

    public static void setCurrentManager(StationManager m) { 
        currentManager = m; 
        System.out.println("Manager set: " + (m != null ? m.getName() : "null"));
        if (m != null && m.getAssignedStation() != null) {
            System.out.println("Manager has assigned station: " + m.getAssignedStation().getName() + " (ID: " + m.getAssignedStation().getStationId() + ")");
        } else {
            System.out.println("Manager has NO assigned station");
        }
    }

    // FXML Components - Panels
    @FXML private Label welcomeLabel;
    @FXML private Button btnLiveStatus, btnAvailSlots, btnBookings, btnReports, btnManageStation, btnCoupons;
    @FXML private VBox liveStatusPanel, availSlotsPanel, bookingsPanel, reportsPanel, manageStationPanel, couponPanel;

    // Live Status
    @FXML private Label cardStationName, cardLocation, cardTotalSlots, cardOperational;
    @FXML private TableView<Booking> todayBookingsTable;
    @FXML private TableColumn<Booking, String> todayCustomerCol, todayStartCol, todayEndCol, todayCostCol, todayStatusCol;

    // Available Slots
    @FXML private TableView<ChargingSlot> availSlotsTable;
    @FXML private TableColumn<ChargingSlot, String> availSlotIdCol, availSlotTypeCol, availSlotPriceCol, availSlotStatusCol;

    // Bookings
    @FXML private TextField bookingSearchField;
    @FXML private TableView<Booking> bookingsTable;
    @FXML private TableColumn<Booking, String> bkIdCol, bkCustomerCol, bkDateCol, bkStartCol, bkEndCol, bkCostCol, bkStatusCol;

    // Reports
    @FXML private Label rptTotalBookings, rptTotalRevenue, rptActiveBookings, rptTotalSlots, reportStatusLabel;

    // Manage Station
    @FXML private TableView<ChargingStation> manageStationTable;
    @FXML private TableColumn<ChargingStation, String> mStationIdCol, mStationNameCol, mStationLocCol, mStationSlotCol, mStationOpsCol;
    @FXML private TitledPane stationFormPane;
    @FXML private TextField formStationName, formStationLocation, formStationSlots, formRatePerKwh;
    @FXML private ComboBox<String> formStationOps;
    @FXML private Button btnSaveStation;
    @FXML private Label errStationName, errStationLocation, errStationSlots, errRatePerKwh, stationFormStatus;

    // Coupon Management
    @FXML private TableView<Coupon> couponTable;
    @FXML private TableColumn<Coupon, String> colCouponCode, colDescription, colDiscount, colMinAmount, colValidUntil, colUsage, colStatus;
    @FXML private TextField couponCode, couponDesc, discountValue, minAmount, usageLimit;
    @FXML private ComboBox<String> discountType;
    @FXML private DatePicker validFrom, validUntil;
    @FXML private Label couponStatus, errCouponCode, errCouponDesc, errDiscountValue, errMinAmount, errValidUntil, errUsageLimit;

    @FXML
    public void initialize() {
        System.out.println("Initializing StationManagerDashboardController...");
        
        if (currentManager != null) {
            welcomeLabel.setText("Welcome, " + currentManager.getName() + "!");
            loadAssignedStation();
        } else {
            System.out.println("WARNING: currentManager is null!");
            welcomeLabel.setText("Welcome! (Manager not loaded)");
        }
        
        setupTodayTable();
        setupAvailSlotsTable();
        setupBookingsTable();
        setupManageStationTable();
        setupCouponTable();
        
        if (formStationOps != null) {
            formStationOps.getSelectionModel().selectFirst();
        }
        
        if (discountType != null) {
            discountType.getSelectionModel().selectFirst();
        }
        
        // Disable past dates in date pickers
        disablePastDates(validFrom);
        disablePastDates(validUntil);
        
        loadManageStationTable();
        showLiveStatusPanel();
    }

    private void disablePastDates(DatePicker datePicker) {
        if (datePicker != null) {
            datePicker.setDayCellFactory(picker -> new DateCell() {
                @Override
                public void updateItem(LocalDate date, boolean empty) {
                    super.updateItem(date, empty);
                    if (date.isBefore(LocalDate.now())) {
                        setDisable(true);
                        setStyle("-fx-background-color: #f0f0f0; -fx-text-fill: #ccc;");
                    }
                }
            });
        }
    }

    private void loadAssignedStation() {
        if (currentManager == null) {
            System.out.println("Cannot load station: manager is null");
            return;
        }
        
        try {
            // Get the assigned station from the manager
            assignedStation = currentManager.getAssignedStation();
            
            if (assignedStation != null) {
                System.out.println("Assigned station loaded: " + assignedStation.getName() + " (ID: " + assignedStation.getStationId() + ")");
                refreshStatusCards();
                loadTodayBookings();
                loadAvailableSlots();
                loadStationBookings();
                loadReportStats();
                loadCoupons();
                
                if (availSlotsPanel != null) availSlotsPanel.setDisable(false);
                if (bookingsPanel != null) bookingsPanel.setDisable(false);
                if (reportsPanel != null) reportsPanel.setDisable(false);
                if (couponPanel != null) couponPanel.setDisable(false);
            } else {
                System.out.println("No station assigned to this manager");
                if (cardStationName != null) cardStationName.setText("No station assigned");
                if (cardLocation != null) cardLocation.setText("Contact admin to assign a station");
                if (cardTotalSlots != null) cardTotalSlots.setText("—");
                if (cardOperational != null) cardOperational.setText("—");
                
                if (availSlotsPanel != null) availSlotsPanel.setDisable(true);
                if (bookingsPanel != null) bookingsPanel.setDisable(true);
                if (reportsPanel != null) reportsPanel.setDisable(true);
                if (couponPanel != null) couponPanel.setDisable(true);
            }
        } catch (Exception e) {
            System.out.println("Error loading assigned station: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void refreshStatusCards() {
        if (assignedStation == null) return;
        
        Platform.runLater(() -> {
            if (cardStationName != null) cardStationName.setText(assignedStation.getName());
            if (cardLocation != null) cardLocation.setText(assignedStation.getLocation());
            if (cardTotalSlots != null) cardTotalSlots.setText(String.valueOf(assignedStation.getTotalSlots()));
            if (cardOperational != null) {
                boolean op = assignedStation.isOperational();
                if (op) {
                    cardOperational.setText("✅ Open (Available for Booking)");
                    cardOperational.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #27ae60;");
                } else {
                    cardOperational.setText("❌ Under Construction (Not Available)");
                    cardOperational.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #e74c3c;");
                }
            }
        });
    }

    // ==================== Panel Navigation ====================
    @FXML public void showLiveStatusPanel() { 
        showPanel(liveStatusPanel); 
        highlightBtn(btnLiveStatus); 
        if (assignedStation != null) loadTodayBookings();
    }
    
    @FXML public void showAvailSlotsPanel() { 
        showPanel(availSlotsPanel); 
        highlightBtn(btnAvailSlots); 
        if (assignedStation != null) loadAvailableSlots(); 
    }
    
    @FXML public void showBookingsPanel() { 
        showPanel(bookingsPanel); 
        highlightBtn(btnBookings); 
        if (assignedStation != null) loadStationBookings(); 
    }
    
    @FXML public void showReportsPanel() { 
        showPanel(reportsPanel); 
        highlightBtn(btnReports); 
        if (assignedStation != null) loadReportStats(); 
    }
    
    @FXML public void showManageStationPanel() { 
        showPanel(manageStationPanel); 
        highlightBtn(btnManageStation); 
        loadManageStationTable(); 
    }
    
    @FXML public void showCouponPanel() { 
        showPanel(couponPanel); 
        highlightBtn(btnCoupons); 
        loadCoupons(); 
    }

    private void showPanel(VBox active) {
        if (active == null) return;
        for (VBox p : new VBox[]{liveStatusPanel, availSlotsPanel, bookingsPanel, reportsPanel, manageStationPanel, couponPanel}) {
            if (p != null) {
                p.setVisible(p == active); 
                p.setManaged(p == active);
            }
        }
    }

    private void highlightBtn(Button active) {
        String on = "-fx-background-color: #8e44ad; -fx-text-fill: white; -fx-background-radius: 4; -fx-cursor: hand; -fx-alignment: CENTER_LEFT;";
        String off = "-fx-background-color: transparent; -fx-text-fill: white; -fx-background-radius: 4; -fx-cursor: hand; -fx-alignment: CENTER_LEFT;";
        for (Button b : new Button[]{btnLiveStatus, btnAvailSlots, btnBookings, btnReports, btnManageStation, btnCoupons}) {
            if (b != null) {
                b.setStyle(b == active ? on : off);
            }
        }
    }

    // ==================== Live Status - Today's Bookings ====================
    private void setupTodayTable() {
        if (todayCustomerCol != null) {
            todayCustomerCol.setCellValueFactory(d -> {
                if (d.getValue().getCustomer() != null) {
                    return new SimpleStringProperty(d.getValue().getCustomer().getName());
                }
                return new SimpleStringProperty("—");
            });
        }
        if (todayStartCol != null) {
            todayStartCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStarttime() != null ? d.getValue().getStarttime().toString() : "—"));
        }
        if (todayEndCol != null) {
            todayEndCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEndtime() != null ? d.getValue().getEndtime().toString() : "—"));
        }
        if (todayCostCol != null) {
            todayCostCol.setCellValueFactory(d -> new SimpleStringProperty(String.format("₹%.2f", d.getValue().getTotalcost())));
        }
        if (todayStatusCol != null) {
            todayStatusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus() != null ? d.getValue().getStatus().toString() : "—"));
        }
    }

    @FXML
    public void loadTodayBookings() {
        if (assignedStation == null || todayBookingsTable == null) {
            if (todayBookingsTable != null) todayBookingsTable.setItems(FXCollections.observableArrayList());
            return;
        }
        
        try {
            String today = java.sql.Date.valueOf(LocalDate.now()).toString();
            // Use eager-fetching method
            List<Booking> allBookings = bookingRepository.findByStationWithCustomer(assignedStation);
            List<Booking> todayBookings = allBookings.stream()
                    .filter(b -> b.getBookingDate() != null && b.getBookingDate().toString().equals(today))
                    .collect(Collectors.toList());
            
            todayBookingsTable.setItems(FXCollections.observableArrayList(todayBookings));
            if (todayBookings.isEmpty()) {
                todayBookingsTable.setPlaceholder(new Label("No bookings today."));
            }
        } catch (Exception e) {
            System.out.println("Error loading today's bookings: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ==================== Available Slots ====================
    private void setupAvailSlotsTable() {
        if (availSlotIdCol != null) {
            availSlotIdCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getSlotId())));
        }
        if (availSlotTypeCol != null) {
            availSlotTypeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getChargeType()));
        }
        if (availSlotPriceCol != null) {
            availSlotPriceCol.setCellValueFactory(d -> new SimpleStringProperty("₹" + d.getValue().getRatePerKwh() + "/kWh"));
        }
        if (availSlotStatusCol != null) {
            availSlotStatusCol.setCellValueFactory(d -> {
                if (assignedStation != null && !assignedStation.isOperational()) {
                    return new SimpleStringProperty("🚫 Not Available (Station Under Construction)");
                }
                return new SimpleStringProperty(d.getValue().isStatus() ? "✅ Available" : "❌ Occupied");
            });
        }
    }

    @FXML
    public void loadAvailableSlots() {
        if (assignedStation == null || availSlotsTable == null) {
            if (availSlotsTable != null) availSlotsTable.setItems(FXCollections.observableArrayList());
            return;
        }
        
        try {
            List<ChargingSlot> slots = chargingSlotRepository.findByStation(assignedStation);
            
            if (slots.isEmpty()) {
                availSlotsTable.setPlaceholder(new Label("No slots found for this station."));
            } else if (!assignedStation.isOperational()) {
                availSlotsTable.setPlaceholder(new Label("Station is under construction. Not available for booking."));
            }
            availSlotsTable.setItems(FXCollections.observableArrayList(slots));
            System.out.println("Available slots loaded: " + slots.size());
        } catch (Exception e) {
            System.out.println("Error loading available slots: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ==================== Bookings ====================
    private void setupBookingsTable() {
        if (bkIdCol != null) {
            bkIdCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getBookingId())));
        }
        if (bkCustomerCol != null) {
            bkCustomerCol.setCellValueFactory(d -> {
                if (d.getValue().getCustomer() != null) {
                    return new SimpleStringProperty(d.getValue().getCustomer().getName());
                }
                return new SimpleStringProperty("—");
            });
        }
        if (bkDateCol != null) {
            bkDateCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getBookingDate() != null ? d.getValue().getBookingDate().toString() : "—"));
        }
        if (bkStartCol != null) {
            bkStartCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStarttime() != null ? d.getValue().getStarttime().toString() : "—"));
        }
        if (bkEndCol != null) {
            bkEndCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEndtime() != null ? d.getValue().getEndtime().toString() : "—"));
        }
        if (bkCostCol != null) {
            bkCostCol.setCellValueFactory(d -> new SimpleStringProperty(String.format("₹%.2f", d.getValue().getTotalcost())));
        }
        if (bkStatusCol != null) {
            bkStatusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus() != null ? d.getValue().getStatus().toString() : "—"));
        }
    }

    @FXML
    public void loadStationBookings() {
        if (assignedStation == null || bookingsTable == null) {
            if (bookingsTable != null) bookingsTable.setItems(FXCollections.observableArrayList());
            return;
        }
        
        try {
            // Use eager-fetching method to load customer data
            List<Booking> allBookings = bookingRepository.findByStationWithCustomer(assignedStation);
            bookingsTable.setItems(FXCollections.observableArrayList(allBookings));
            if (allBookings.isEmpty()) {
                bookingsTable.setPlaceholder(new Label("No bookings found for this station."));
            }
            System.out.println("Station bookings loaded: " + allBookings.size());
        } catch (Exception e) {
            System.out.println("Error loading station bookings: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    public void handleBookingSearch() {
        if (assignedStation == null || bookingsTable == null) return;
        
        String query = bookingSearchField.getText().trim().toLowerCase();
        if (query.isEmpty()) { 
            loadStationBookings(); 
            return; 
        }
        
        try {
            // Use eager-fetching method
            List<Booking> allBookings = bookingRepository.findByStationWithCustomer(assignedStation);
            List<Booking> filtered = allBookings.stream()
                    .filter(b -> b.getCustomer() != null && b.getCustomer().getName().toLowerCase().contains(query))
                    .collect(Collectors.toList());
            bookingsTable.setItems(FXCollections.observableArrayList(filtered));
        } catch (Exception e) {
            System.out.println("Error searching bookings: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ==================== Reports ====================
    @FXML
    public void loadReportStats() {
        if (assignedStation == null) return;
        
        try {
            // Use eager-fetching method
            List<Booking> all = bookingRepository.findByStationWithCustomer(assignedStation);
            int totalBookings = all.size();
            int activeBookings = (int) all.stream().filter(Booking::isActive).count();
            double revenue = all.stream().mapToDouble(Booking::getTotalcost).sum();
            int totalSlots = chargingSlotRepository.findByStation(assignedStation).size();
            
            Platform.runLater(() -> {
                if (rptTotalBookings != null) rptTotalBookings.setText(String.valueOf(totalBookings));
                if (rptActiveBookings != null) rptActiveBookings.setText(String.valueOf(activeBookings));
                if (rptTotalRevenue != null) rptTotalRevenue.setText(String.format("%.2f", revenue));
                if (rptTotalSlots != null) rptTotalSlots.setText(String.valueOf(totalSlots));
                showLabel(reportStatusLabel, "✓ Stats refreshed.", true);
            });
        } catch (Exception e) {
            System.out.println("Error loading report stats: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ==================== Manage Station ====================
    private void setupManageStationTable() {
        if (mStationIdCol != null) {
            mStationIdCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getStationId())));
        }
        if (mStationNameCol != null) {
            mStationNameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        }
        if (mStationLocCol != null) {
            mStationLocCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getLocation()));
        }
        if (mStationSlotCol != null) {
            mStationSlotCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getTotalSlots())));
        }
        if (mStationOpsCol != null) {
            mStationOpsCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isOperational() ? "✅ Yes" : "❌ No"));
        }
    }

    public void loadManageStationTable() {
        if (manageStationTable == null) return;
        try {
            List<ChargingStation> allStations = stationRepository.findAll();
            manageStationTable.setItems(FXCollections.observableArrayList(allStations));
            System.out.println("Manage station table loaded with " + allStations.size() + " stations");
        } catch (Exception e) {
            System.out.println("Error loading manage station table: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML 
    public void validateStationNameLive() {
        if (formStationName == null || errStationName == null) return;
        String v = formStationName.getText().trim();
        if (v.isEmpty()) setFieldError(formStationName, errStationName, "Station name required.");
        else if (v.length() < 2) setFieldError(formStationName, errStationName, "At least 2 characters.");
        else clearFieldError(formStationName, errStationName);
    }
    
    @FXML 
    public void validateStationLocationLive() {
        if (formStationLocation == null || errStationLocation == null) return;
        String v = formStationLocation.getText().trim();
        if (v.isEmpty()) setFieldError(formStationLocation, errStationLocation, "Location required.");
        else clearFieldError(formStationLocation, errStationLocation);
    }
    
    @FXML 
    public void validateStationSlotsLive() {
        if (formStationSlots == null || errStationSlots == null) return;
        String v = formStationSlots.getText().trim();
        if (v.isEmpty()) setFieldError(formStationSlots, errStationSlots, "Total slots required.");
        else {
            try { 
                int n = Integer.parseInt(v); 
                if (n <= 0) throw new NumberFormatException(); 
                clearFieldError(formStationSlots, errStationSlots); 
            } catch (NumberFormatException e) { 
                setFieldError(formStationSlots, errStationSlots, "Positive number."); 
            }
        }
    }
    
    @FXML 
    public void validateRatePerKwhLive() {
        if (formRatePerKwh == null || errRatePerKwh == null) return;
        String v = formRatePerKwh.getText().trim();
        if (v.isEmpty()) setFieldError(formRatePerKwh, errRatePerKwh, "Rate per kWh required.");
        else {
            try { 
                double r = Double.parseDouble(v); 
                if (r <= 0) throw new NumberFormatException(); 
                clearFieldError(formRatePerKwh, errRatePerKwh); 
            } catch (NumberFormatException e) { 
                setFieldError(formRatePerKwh, errRatePerKwh, "Positive number."); 
            }
        }
    }

    @FXML
    public void handleSaveStation() {
        validateStationNameLive(); 
        validateStationLocationLive(); 
        validateStationSlotsLive(); 
        validateRatePerKwhLive();
        
        if (isErrorVisible(errStationName) || isErrorVisible(errStationLocation) || 
            isErrorVisible(errStationSlots) || isErrorVisible(errRatePerKwh)) return;
        
        String name = formStationName.getText().trim();
        String location = formStationLocation.getText().trim();
        int slots = Integer.parseInt(formStationSlots.getText().trim());
        boolean ops = "Yes".equals(formStationOps.getValue());
        double rate = Double.parseDouble(formRatePerKwh.getText().trim());
        
        try {
            if (editingStation == null) {
                // ADD NEW STATION - Check if manager already has a station
                if (currentManager.getAssignedStation() != null) {
                    showLabel(stationFormStatus, "⚠ You already have a station. Delete it first to add a new one.", false);
                    return;
                }
                
                ChargingStation station = new ChargingStation();
                station.setName(name);
                station.setLocation(location);
                station.setTotalSlots(slots);
                station.setOperational(ops);
                station.setManager(currentManager);
                station = stationRepository.save(station);
                
                // Create charging slots
                List<ChargingSlot> slotList = new ArrayList<>();
                for (int i = 1; i <= slots; i++) {
                    ChargingSlot slot = new ChargingSlot();
                    slot.setChargeType("Type " + i);
                    slot.setStatus(true);
                    slot.setRatePerKwh(rate);
                    slot.setStation(station);
                    slotList.add(slot);
                }
                chargingSlotRepository.saveAll(slotList);
                
                // Update manager's assigned station
                currentManager.setAssignedStation(station);
                stationManagerRepository.save(currentManager);
                assignedStation = station;
                
                showLabel(stationFormStatus, "✓ Station added and assigned to you!", true);
                loadAssignedStation();
            } else {
                // EDIT EXISTING STATION
                System.out.println("Editing station ID: " + editingStation.getStationId());
                System.out.println("Assigned station ID: " + (assignedStation != null ? assignedStation.getStationId() : "null"));
                
                // Check if this is the manager's assigned station
                if (assignedStation == null || assignedStation.getStationId() != editingStation.getStationId()) {
                    showLabel(stationFormStatus, "⚠ You can only edit your own assigned station.", false);
                    return;
                }
                
                editingStation.setName(name);
                editingStation.setLocation(location);
                editingStation.setOperational(ops);
                // Don't update totalSlots to avoid issues
                stationRepository.save(editingStation);
                
                // Update rate for existing slots
                if (editingStation.getChargingSlots() != null && !editingStation.getChargingSlots().isEmpty()) {
                    for (ChargingSlot slot : editingStation.getChargingSlots()) {
                        slot.setRatePerKwh(rate);
                        chargingSlotRepository.save(slot);
                    }
                }
                
                showLabel(stationFormStatus, "✓ Station updated successfully.", true);
                editingStation = null;
                btnSaveStation.setText("➕ Add Station");
                
                // Refresh assigned station reference
                loadAssignedStation();
            }
            
            clearForm();
            loadManageStationTable();
            
        } catch (Exception e) {
            showLabel(stationFormStatus, "⚠ Failed: " + e.getMessage(), false);
            e.printStackTrace();
        }
    }

    @FXML
    public void handleEditStation() {
        ChargingStation selected = manageStationTable.getSelectionModel().getSelectedItem();
        hideLabel(stationFormStatus);
        
        System.out.println("handleEditStation called - Selected station ID: " + (selected != null ? selected.getStationId() : "null"));
        System.out.println("Assigned station ID: " + (assignedStation != null ? assignedStation.getStationId() : "null"));
        
        if (selected == null) { 
            showLabel(stationFormStatus, "⚠ Select a station to edit.", false); 
            return; 
        }
        
        // Check if this is the manager's assigned station
        if (assignedStation == null) {
            showLabel(stationFormStatus, "⚠ You don't have an assigned station. Contact admin.", false);
            return;
        }
        
        if (assignedStation.getStationId() != selected.getStationId()) {
            System.out.println("Station ID mismatch: assigned=" + assignedStation.getStationId() + ", selected=" + selected.getStationId());
            showLabel(stationFormStatus, "⚠ You can only edit your own assigned station.\nYour station: " + assignedStation.getName(), false);
            return;
        }
        
        editingStation = selected;
        formStationName.setText(selected.getName());
        formStationLocation.setText(selected.getLocation());
        formStationSlots.setText(String.valueOf(selected.getTotalSlots()));
        formStationOps.setValue(selected.isOperational() ? "Yes" : "No");
        if (selected.getChargingSlots() != null && !selected.getChargingSlots().isEmpty())
            formRatePerKwh.setText(String.valueOf(selected.getChargingSlots().get(0).getRatePerKwh()));
        
        clearFieldError(formStationName, errStationName);
        clearFieldError(formStationLocation, errStationLocation);
        clearFieldError(formStationSlots, errStationSlots);
        clearFieldError(formRatePerKwh, errRatePerKwh);
        
        stationFormPane.setExpanded(true);
        btnSaveStation.setText("💾 Update Station");
        showLabel(stationFormStatus, "Editing: " + selected.getName(), true);
    }

    @FXML
    public void handleRemoveStation() {
        ChargingStation selected = manageStationTable.getSelectionModel().getSelectedItem();
        hideLabel(stationFormStatus);
        
        if (selected == null) { 
            showLabel(stationFormStatus, "⚠ Select a station to remove.", false); 
            return; 
        }
        
        // Check if this is the manager's assigned station
        if (assignedStation == null || assignedStation.getStationId() != selected.getStationId()) {
            showLabel(stationFormStatus, "⚠ You can only delete your own assigned station.", false);
            return;
        }
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Remove Station");
        confirm.setHeaderText("Remove \"" + selected.getName() + "\"?");
        confirm.setContentText("This will permanently delete the station and all its slots and bookings.");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                try { 
                    // Clear assignment from manager
                    currentManager.setAssignedStation(null);
                    stationManagerRepository.save(currentManager);
                    
                    stationRepository.delete(selected);
                    assignedStation = null;
                    
                    loadManageStationTable();
                    loadAssignedStation();
                    
                    if (availSlotsTable != null) availSlotsTable.setItems(FXCollections.observableArrayList());
                    if (bookingsTable != null) bookingsTable.setItems(FXCollections.observableArrayList());
                    if (todayBookingsTable != null) todayBookingsTable.setItems(FXCollections.observableArrayList());
                    
                    showLabel(stationFormStatus, "✓ Station removed. You can now add a new station.", true);
                } catch (Exception e) { 
                    showLabel(stationFormStatus, "⚠ Remove failed: " + e.getMessage(), false); 
                }
            }
        });
    }

    @FXML
    public void handleClearForm() {
        editingStation = null;
        clearForm();
        hideLabel(stationFormStatus);
        btnSaveStation.setText("➕ Add Station");
    }

    private void clearForm() {
        if (formStationName != null) formStationName.clear(); 
        if (formStationLocation != null) formStationLocation.clear(); 
        if (formStationSlots != null) formStationSlots.clear(); 
        if (formRatePerKwh != null) formRatePerKwh.clear();
        if (formStationOps != null) formStationOps.getSelectionModel().selectFirst();
        if (formStationName != null) formStationName.setStyle(""); 
        if (formStationLocation != null) formStationLocation.setStyle(""); 
        if (formStationSlots != null) formStationSlots.setStyle(""); 
        if (formRatePerKwh != null) formRatePerKwh.setStyle("");
        hideLabel(errStationName); 
        hideLabel(errStationLocation); 
        hideLabel(errStationSlots); 
        hideLabel(errRatePerKwh);
    }

    // ==================== Coupon Management ====================
    private void setupCouponTable() {
        if (colCouponCode != null) {
            colCouponCode.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCouponCode()));
        }
        if (colDescription != null) {
            colDescription.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDescription()));
        }
        if (colDiscount != null) {
            colDiscount.setCellValueFactory(d -> {
                String value = d.getValue().getDiscountValue() + (d.getValue().getDiscountType().equals("PERCENTAGE") ? "%" : " ₹");
                return new SimpleStringProperty(value);
            });
        }
        if (colMinAmount != null) {
            colMinAmount.setCellValueFactory(d -> new SimpleStringProperty("₹" + d.getValue().getMinBookingAmount()));
        }
        if (colValidUntil != null) {
            colValidUntil.setCellValueFactory(d -> {
                if (d.getValue().getValidUntil() != null) {
                    return new SimpleStringProperty(d.getValue().getValidUntil().toString());
                }
                return new SimpleStringProperty("Never");
            });
        }
        if (colUsage != null) {
            colUsage.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUsedCount() + "/" + d.getValue().getUsageLimit()));
        }
        if (colStatus != null) {
            colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isValid() ? "✅ Active" : "❌ Inactive"));
            colStatus.setCellFactory(col -> new TableCell<Coupon, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        setText(item);
                        setStyle(item.contains("Active") ? "-fx-text-fill: #27ae60;" : "-fx-text-fill: #e74c3c;");
                    }
                }
            });
        }
    }

    @FXML
    public void loadCoupons() {
        if (assignedStation == null || couponTable == null) return;
        try {
            List<Coupon> coupons = couponRepository.findByStation(assignedStation);
            couponTable.setItems(FXCollections.observableArrayList(coupons));
        } catch (Exception e) {
            System.out.println("Error loading coupons: " + e.getMessage());
        }
    }

    @FXML
    public void handleCreateCoupon() {
        boolean valid = true;
        
        if (couponCode.getText().trim().isEmpty()) {
            setFieldError(couponCode, errCouponCode, "Coupon code required");
            valid = false;
        } else {
            clearFieldError(couponCode, errCouponCode);
        }
        
        if (couponDesc.getText().trim().isEmpty()) {
            setFieldError(couponDesc, errCouponDesc, "Description required");
            valid = false;
        } else {
            clearFieldError(couponDesc, errCouponDesc);
        }
        
        if (discountValue.getText().trim().isEmpty()) {
            setFieldError(discountValue, errDiscountValue, "Discount value required");
            valid = false;
        } else {
            try {
                double v = Double.parseDouble(discountValue.getText().trim());
                if (v <= 0) throw new NumberFormatException();
                clearFieldError(discountValue, errDiscountValue);
            } catch (NumberFormatException e) {
                setFieldError(discountValue, errDiscountValue, "Positive number");
                valid = false;
            }
        }
        
        if (minAmount.getText().trim().isEmpty()) {
            setFieldError(minAmount, errMinAmount, "Min amount required");
            valid = false;
        } else {
            try {
                double v = Double.parseDouble(minAmount.getText().trim());
                if (v < 0) throw new NumberFormatException();
                clearFieldError(minAmount, errMinAmount);
            } catch (NumberFormatException e) {
                setFieldError(minAmount, errMinAmount, "Valid amount");
                valid = false;
            }
        }
        
        if (usageLimit.getText().trim().isEmpty()) {
            setFieldError(usageLimit, errUsageLimit, "Usage limit required");
            valid = false;
        } else {
            try {
                int v = Integer.parseInt(usageLimit.getText().trim());
                if (v <= 0) throw new NumberFormatException();
                clearFieldError(usageLimit, errUsageLimit);
            } catch (NumberFormatException e) {
                setFieldError(usageLimit, errUsageLimit, "Positive number");
                valid = false;
            }
        }
        
        // VALIDATE VALID FROM DATE - Cannot be in past
        if (validFrom.getValue() != null) {
            LocalDate today = LocalDate.now();
            if (validFrom.getValue().isBefore(today)) {
                setFieldError(validFrom, errValidUntil, "Valid From date cannot be in the past");
                valid = false;
            } else {
                clearFieldError(validFrom, errValidUntil);
            }
        }
        
        // VALIDATE VALID UNTIL DATE - Cannot be in past
        if (validUntil.getValue() != null) {
            LocalDate today = LocalDate.now();
            if (validUntil.getValue().isBefore(today)) {
                setFieldError(validUntil, errValidUntil, "Valid Until date cannot be in the past");
                valid = false;
            } else {
                clearFieldError(validUntil, errValidUntil);
            }
        }
        
        // VALIDATE THAT VALID UNTIL IS AFTER VALID FROM (if both are set)
        if (validFrom.getValue() != null && validUntil.getValue() != null) {
            if (validUntil.getValue().isBefore(validFrom.getValue())) {
                setFieldError(validUntil, errValidUntil, "Valid Until must be after Valid From");
                valid = false;
            }
        }
        
        if (!valid) return;
        
        if (couponRepository.findByCouponCode(couponCode.getText().trim().toUpperCase()).isPresent()) {
            showLabel(couponStatus, "⚠ Coupon code already exists!", false);
            return;
        }
        
        try {
            Coupon coupon = new Coupon();
            coupon.setCouponCode(couponCode.getText().trim().toUpperCase());
            coupon.setDescription(couponDesc.getText().trim());
            coupon.setDiscountValue(Double.parseDouble(discountValue.getText().trim()));
            coupon.setDiscountType(discountType.getValue() != null ? discountType.getValue() : "PERCENTAGE");
            coupon.setMinBookingAmount(Double.parseDouble(minAmount.getText().trim()));
            coupon.setUsageLimit(Integer.parseInt(usageLimit.getText().trim()));
            coupon.setUsedCount(0);
            coupon.setActive(true);
            coupon.setStation(assignedStation);
            coupon.setCreatedBy(currentManager);
            coupon.setCreatedAt(new Date());
            
            if (validFrom.getValue() != null) {
                coupon.setValidFrom(java.sql.Date.valueOf(validFrom.getValue()));
            }
            if (validUntil.getValue() != null) {
                coupon.setValidUntil(java.sql.Date.valueOf(validUntil.getValue()));
            }
            
            couponRepository.save(coupon);
            
            couponCode.clear();
            couponDesc.clear();
            discountValue.clear();
            minAmount.clear();
            usageLimit.clear();
            validFrom.setValue(null);
            validUntil.setValue(null);
            discountType.setValue("PERCENTAGE");
            
            showLabel(couponStatus, "✓ Coupon created successfully!", true);
            loadCoupons();
            
        } catch (Exception e) {
            showLabel(couponStatus, "⚠ Failed to create coupon: " + e.getMessage(), false);
            e.printStackTrace();
        }
    }

    @FXML
    public void handleDeactivateCoupon() {
        Coupon selected = couponTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showLabel(couponStatus, "⚠ Select a coupon to deactivate.", false);
            return;
        }
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Deactivate Coupon");
        confirm.setHeaderText("Deactivate coupon '" + selected.getCouponCode() + "'?");
        confirm.setContentText("Deactivated coupons cannot be used for future bookings.");
        
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                selected.setActive(false);
                couponRepository.save(selected);
                loadCoupons();
                showLabel(couponStatus, "✓ Coupon deactivated.", true);
            }
        });
    }

    // ==================== Logout ====================
    @FXML
    public void handleLogout() {
        currentManager = null; 
        assignedStation = null;
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/login.fxml"));
            loader.setControllerFactory(springContext::getBean);
            Parent root = loader.load();
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("EV Charge Hub Login");
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) { 
            e.printStackTrace(); 
        }
    }

    // ==================== Helper Methods ====================
    private void setFieldError(Control field, Label errorLabel, String message) {
        field.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
        if (errorLabel != null) { 
            errorLabel.setText("⚠ " + message); 
            errorLabel.setVisible(true); 
            errorLabel.setManaged(true); 
        }
    }
    
    private void clearFieldError(Control field, Label errorLabel) {
        field.setStyle("");
        if (errorLabel != null) { 
            errorLabel.setVisible(false); 
            errorLabel.setManaged(false); 
        }
    }
    
    private void showLabel(Label label, String msg, boolean success) {
        if (label == null) return;
        label.setText(msg);
        label.setStyle(success ? "-fx-text-fill: #27ae60;" : "-fx-text-fill: #e74c3c;");
        label.setVisible(true); 
        label.setManaged(true);
        
        new Thread(() -> {
            try { Thread.sleep(3000); } catch (InterruptedException e) {}
            Platform.runLater(() -> hideLabel(label));
        }).start();
    }
    
    private void hideLabel(Label label) { 
        if (label != null) {
            label.setVisible(false); 
            label.setManaged(false); 
        }
    }
    
    private boolean isErrorVisible(Label label) { 
        return label != null && label.isVisible(); 
    }
}