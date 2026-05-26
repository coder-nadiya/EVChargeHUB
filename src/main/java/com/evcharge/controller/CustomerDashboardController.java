package com.evcharge.controller;

import com.evcharge.model.*;
import org.hibernate.Hibernate;
import com.evcharge.repository.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class CustomerDashboardController {

    @Autowired private CustomerRepository customerRepository;
    @Autowired private StationRepository stationRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private ChargingSlotRepository chargingSlotRepository;
    @Autowired private FeedbackRepository feedbackRepository;
    @Autowired private ConfigurableApplicationContext springContext;

    // FXML Components
    @FXML private Label welcomeLabel;
    @FXML private Button btnSearchStations, btnMyBookings, btnProfile;
    @FXML private VBox searchPanel, bookingsPanel;
    @FXML private ScrollPane profilePanel;
    @FXML private TextField searchBar;
    @FXML private Label searchError;
    @FXML private TableView<StationRow> stationTable;
    @FXML private TableColumn<StationRow, String> colStationName, colStationLoc, colAvailSlots, colPricePerHour, colOperational;
    @FXML private VBox stationInfoCard;
    @FXML private Label infoStationName, infoLocation, infoTotalSlots, infoStatus, infoPricePerHour, infoSlotTypes;
    @FXML private GridPane slotsGrid;
    @FXML private VBox scheduleBox;
    @FXML private TableView<BookingSlotRow> slotScheduleTable;
    @FXML private DatePicker bookingDate;
    @FXML private TextField startTimeField, endTimeField;
    @FXML private Label bookingDateError, startTimeError, endTimeError, bookingStatus;
    @FXML private TableView<BookingRow> myBookingsTable;
    @FXML private TableColumn<BookingRow, String> myBookingIdCol, myBookingStationCol, myBookingDateCol,
            myBookingStartCol, myBookingEndCol, myBookingCostCol, myBookingStatusCol;
    @FXML private Label cancelStatus;
    @FXML private ComboBox<BookingRow> feedbackBookingCombo;
    @FXML private ComboBox<Integer> ratingCombo;
    @FXML private TextField feedbackMessageField;
    @FXML private Label feedbackStatus;
    @FXML private TextField profileCustId, profileName, profileEmail, profileRegDate,
            profileVehicleType, profileVehicleNum, profileLicense;
    @FXML private Label profileNameError, profileVehicleTypeError, profileVehicleNumError, profileLicenseError, profileStatus;
    @FXML private PasswordField currentPasswordField, newPasswordField, confirmNewPasswordField;
    @FXML private Label currentPasswordError, newPasswordError, confirmNewPasswordError, passwordChangeStatus;

    // DTO for station display
    public static class StationRow {
        private final int id;
        private final String name;
        private final String location;
        private final int totalSlots;
        private final double pricePerKwh;
        private final boolean operational;
        private final List<SlotRow> slots;

        public StationRow(ChargingStation s) {
            this.id = s.getStationId();
            this.name = s.getName();
            this.location = s.getLocation();
            this.totalSlots = s.getTotalSlots();
            this.operational = s.isOperational();
            if (s.getChargingSlots() != null && !s.getChargingSlots().isEmpty()) {
                this.pricePerKwh = s.getChargingSlots().get(0).getRatePerKwh();
                this.slots = s.getChargingSlots().stream().map(SlotRow::new).collect(Collectors.toList());
            } else {
                this.pricePerKwh = 0;
                this.slots = null;
            }
        }
        public int getId() { return id; }
        public String getName() { return name; }
        public String getLocation() { return location; }
        public int getTotalSlots() { return totalSlots; }
        public double getPricePerKwh() { return pricePerKwh; }
        public boolean isOperational() { return operational; }
        public List<SlotRow> getSlots() { return slots; }
    }

    // DTO for slot display
    public static class SlotRow {
        private final int slotId;
        private final String chargeType;
        private final double ratePerKwh;
        private final boolean status;
        
        public SlotRow(ChargingSlot s) {
            this.slotId = s.getSlotId();
            this.chargeType = s.getChargeType();
            this.ratePerKwh = s.getRatePerKwh();
            this.status = s.isStatus();
        }
        public int getSlotId() { return slotId; }
        public String getChargeType() { return chargeType; }
        public double getRatePerKwh() { return ratePerKwh; }
        public boolean isStatus() { return status; }
    }

    // DTO for booking display (avoids lazy loading issues)
    public static class BookingRow {
        private final int id;
        private final String stationName;
        private final String bookingDate;
        private final String startTime;
        private final String endTime;
        private final double cost;
        private final String status;
        
        public BookingRow(Booking b) {
            this.id = b.getBookingId();
            this.stationName = b.getStation() != null ? b.getStation().getName() : "—";
            this.bookingDate = b.getBookingDate() != null ? b.getBookingDate().toString() : "—";
            this.startTime = b.getStarttime() != null ? b.getStarttime().toString() : "—";
            this.endTime = b.getEndtime() != null ? b.getEndtime().toString() : "—";
            this.cost = b.getTotalcost();
            this.status = b.getStatus() != null ? b.getStatus().toString() : "—";
        }
        public int getId() { return id; }
        public String getStationName() { return stationName; }
        public String getBookingDate() { return bookingDate; }
        public String getStartTime() { return startTime; }
        public String getEndTime() { return endTime; }
        public double getCost() { return cost; }
        public String getStatus() { return status; }
    }

    // DTO for slot schedule
    public static class BookingSlotRow {
        private final String date;
        private final String startTime;
        private final String endTime;
        private final String status;
        
        public BookingSlotRow(Booking b) {
            this.date = b.getBookingDate() != null ? b.getBookingDate().toString() : "—";
            this.startTime = b.getStarttime() != null ? b.getStarttime().toString() : "—";
            this.endTime = b.getEndtime() != null ? b.getEndtime().toString() : "—";
            this.status = b.getStatus() != null ? b.getStatus().toString() : "—";
        }
        public String getDate() { return date; }
        public String getStartTime() { return startTime; }
        public String getEndTime() { return endTime; }
        public String getStatus() { return status; }
    }

    private static Customer currentCustomer;
    private SlotRow selectedSlot = null;
    private StationRow currentStation = null;

    public static void setCurrentCustomer(Customer c) { currentCustomer = c; }

    @FXML
    public void initialize() {
        setupStationTable();
        setupBookingsTable();
        setupSlotScheduleTable();
        setupFeedbackCombo();
        loadAllStations();
        
        if (currentCustomer != null) {
            welcomeLabel.setText("Welcome, " + currentCustomer.getName() + "!");
            loadMyBookings();
            populateProfile();
            loadCompletedBookings();
        }
        
        showSearchTab();
    }

    // ==================== Navigation ====================
    @FXML public void showSearchTab() { showPanel(searchPanel); highlightSidebar(btnSearchStations); }
    @FXML public void showBookingsTab() { showPanel(bookingsPanel); highlightSidebar(btnMyBookings); loadMyBookings(); loadCompletedBookings(); }
    @FXML public void showProfileTab() { showPanel(profilePanel); highlightSidebar(btnProfile); }

    private void showPanel(javafx.scene.Node panel) {
        searchPanel.setVisible(panel == searchPanel); searchPanel.setManaged(panel == searchPanel);
        bookingsPanel.setVisible(panel == bookingsPanel); bookingsPanel.setManaged(panel == bookingsPanel);
        profilePanel.setVisible(panel == profilePanel); profilePanel.setManaged(panel == profilePanel);
    }

    private void highlightSidebar(Button active) {
        String on = "-fx-background-color: #3498db; -fx-text-fill: white; -fx-background-radius: 4; -fx-cursor: hand; -fx-alignment: CENTER_LEFT;";
        String off = "-fx-background-color: transparent; -fx-text-fill: white; -fx-background-radius: 4; -fx-cursor: hand; -fx-alignment: CENTER_LEFT;";
        btnSearchStations.setStyle(btnSearchStations == active ? on : off);
        btnMyBookings.setStyle(btnMyBookings == active ? on : off);
        btnProfile.setStyle(btnProfile == active ? on : off);
    }

    // ==================== Station Table ====================
    private void setupStationTable() {
        colStationName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        colStationLoc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getLocation()));
        colAvailSlots.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getTotalSlots())));
        colPricePerHour.setCellValueFactory(d -> {
            double rate = d.getValue().getPricePerKwh();
            if (rate > 0) {
                return new SimpleStringProperty("₹" + rate + "/kWh");
            }
            return new SimpleStringProperty("—");
        });
        colOperational.setCellValueFactory(d -> {
            if (!d.getValue().isOperational()) {
                return new SimpleStringProperty("❌ Under Construction");
            }
            return new SimpleStringProperty("✅ Open");
        });

        stationTable.setRowFactory(tv -> new TableRow<StationRow>() {
            @Override
            protected void updateItem(StationRow item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) {
                    setStyle("");
                } else if (!item.isOperational()) {
                    setStyle("-fx-background-color: #fdecea;");
                } else {
                    setStyle("");
                }
            }
        });

        stationTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null) {
                currentStation = selected;
                showStationInfoCard(selected);
                buildSlotButtons(selected);
            } else {
                stationInfoCard.setVisible(false);
                stationInfoCard.setManaged(false);
                slotsGrid.getChildren().clear();
                scheduleBox.setVisible(false);
                scheduleBox.setManaged(false);
            }
        });
    }

    private void showStationInfoCard(StationRow row) {
        infoStationName.setText(row.getName());
        infoLocation.setText(row.getLocation());
        infoTotalSlots.setText(String.valueOf(row.getTotalSlots()));
        
        if (!row.isOperational()) {
            infoStatus.setText("❌ Under Construction (Not Available for Booking)");
            infoStatus.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
            bookingDate.setDisable(true);
            startTimeField.setDisable(true);
            endTimeField.setDisable(true);
            infoSlotTypes.setText("Station is under construction. No bookings allowed.");
        } else {
            infoStatus.setText("✅ Open (Available)");
            infoStatus.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");
            bookingDate.setDisable(false);
            startTimeField.setDisable(false);
            endTimeField.setDisable(false);
        }
        
        if (row.getSlots() != null && !row.getSlots().isEmpty()) {
            infoPricePerHour.setText("₹" + row.getPricePerKwh() + "/kWh");
            String types = row.getSlots().stream()
                    .map(slot -> slot.getChargeType() + (slot.isStatus() ? " ✅" : " ❌"))
                    .collect(Collectors.joining("  |  "));
            infoSlotTypes.setText(types.isEmpty() ? "No slots" : types);
        } else {
            infoPricePerHour.setText("—");
            infoSlotTypes.setText("No slots configured");
        }
        
        stationInfoCard.setVisible(true);
        stationInfoCard.setManaged(true);
    }

    private void buildSlotButtons(StationRow station) {
        slotsGrid.getChildren().clear();
        if (station.getSlots() == null || station.getSlots().isEmpty()) {
            Label noSlots = new Label("No slots available for this station.");
            slotsGrid.add(noSlots, 0, 0);
            return;
        }
        
        int col = 0, row = 0;
        for (SlotRow slot : station.getSlots()) {
            Button slotBtn = new Button("Slot " + slot.getSlotId());
            slotBtn.setPrefWidth(80);
            slotBtn.setPrefHeight(60);
            
            if (!station.isOperational()) {
                slotBtn.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 5; -fx-opacity: 0.6;");
                slotBtn.setDisable(true);
                slotBtn.setTooltip(new Tooltip("Station is under construction"));
            } else {
                slotBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 5;");
                slotBtn.setOnAction(e -> showSlotSchedule(slot));
            }
            slotsGrid.add(slotBtn, col, row);
            col++;
            if (col >= 4) {
                col = 0;
                row++;
            }
        }
    }

    private void setupSlotScheduleTable() {
        slotScheduleTable.getColumns().clear();
        
        TableColumn<BookingSlotRow, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDate()));
        
        TableColumn<BookingSlotRow, String> startCol = new TableColumn<>("Start");
        startCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStartTime()));
        
        TableColumn<BookingSlotRow, String> endCol = new TableColumn<>("End");
        endCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getEndTime()));
        
        TableColumn<BookingSlotRow, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus()));
        
        slotScheduleTable.getColumns().addAll(dateCol, startCol, endCol, statusCol);
        slotScheduleTable.setPrefHeight(150);
    }

    private void showSlotSchedule(SlotRow slot) {
        this.selectedSlot = slot;
        scheduleBox.setVisible(true);
        scheduleBox.setManaged(true);

        List<Booking> bookings = bookingRepository.findBySlotId(slot.getSlotId());
        List<BookingSlotRow> rows = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CONFIRMED || b.getStatus() == BookingStatus.PENDING)
                .map(BookingSlotRow::new)
                .collect(Collectors.toList());
        
        slotScheduleTable.setItems(FXCollections.observableArrayList(rows));
    }

    public void loadAllStations() {
        List<ChargingStation> stations = stationRepository.findAllWithSlots();
        List<StationRow> rows = stations.stream().map(StationRow::new).collect(Collectors.toList());
        stationTable.setItems(FXCollections.observableArrayList(rows));
    }

    @FXML
    public void handleStationSearch() {
        String query = searchBar.getText().trim().toLowerCase();
        hideLabel(searchError);
        stationInfoCard.setVisible(false); stationInfoCard.setManaged(false);
        slotsGrid.getChildren().clear();
        scheduleBox.setVisible(false); scheduleBox.setManaged(false);
        
        if (query.isEmpty()) {
            stationTable.setItems(FXCollections.observableArrayList());
            showLabel(searchError, "⚠ Enter station name or location to search.", false);
            return;
        }
        if (query.length() < 2) { showLabel(searchError, "⚠ Enter at least 2 characters.", false); return; }
        
        List<ChargingStation> all = stationRepository.findAllWithSlots();
        List<StationRow> results = all.stream()
                .filter(s -> s.getLocation().toLowerCase().contains(query) || s.getName().toLowerCase().contains(query))
                .map(StationRow::new)
                .collect(Collectors.toList());
        
        if (results.isEmpty()) {
            showLabel(searchError, "No stations found for \"" + query + "\".", false);
            stationTable.setItems(FXCollections.observableArrayList());
        } else {
            stationTable.setItems(FXCollections.observableArrayList(results));
        }
    }

    @FXML
    public void handleClearSearch() {
        searchBar.clear();
        hideLabel(searchError);
        stationInfoCard.setVisible(false); stationInfoCard.setManaged(false);
        slotsGrid.getChildren().clear();
        scheduleBox.setVisible(false); scheduleBox.setManaged(false);
        loadAllStations();
    }
    
    

    // ==================== Booking ====================
    @FXML
    public void validateStartTimeLive() {
        validateTimeField(startTimeField, startTimeError);
        
        // Additional validation for past time
        if (bookingDate.getValue() != null && !startTimeField.getText().trim().isEmpty()) {
            try {
                DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm");
                LocalTime start = LocalTime.parse(startTimeField.getText().trim(), fmt);
                LocalDate date = bookingDate.getValue();
                
                if (isTimeInPast(date, start)) {
                    setFieldError(startTimeField, startTimeError, "Start time cannot be in the past.");
                }
            } catch (Exception e) {
                // Invalid format - already handled by validateTimeField
            }
        }
    }

    @FXML
    public void validateEndTimeLive() {
        validateTimeField(endTimeField, endTimeError);
        
        // Additional validation for past time
        if (bookingDate.getValue() != null && !endTimeField.getText().trim().isEmpty()) {
            try {
                DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm");
                LocalTime end = LocalTime.parse(endTimeField.getText().trim(), fmt);
                LocalDate date = bookingDate.getValue();
                
                if (isTimeInPast(date, end)) {
                    setFieldError(endTimeField, endTimeError, "End time cannot be in the past.");
                }
            } catch (Exception e) {
                // Invalid format - already handled by validateTimeField
            }
        }
    }

    private void validateTimeField(TextField field, Label lbl) {
        String v = field.getText().trim();
        if (v.isEmpty()) setFieldError(field, lbl, "Time is required.");
        else if (!v.matches("^([01]?[0-9]|2[0-3]):[0-5][0-9]$")) setFieldError(field, lbl, "Use HH:MM format.");
        else clearFieldError(field, lbl);
    }

    @FXML
    public void handleBookSlot() {
        hideLabel(bookingDateError);
        hideLabel(startTimeError);
        hideLabel(endTimeError);
        hideLabel(bookingStatus);

        if (selectedSlot == null) {
            showLabel(bookingStatus, "⚠ Please select a slot by clicking on a slot button.", false);
            return;
        }

        StationRow selectedRow = stationTable.getSelectionModel().getSelectedItem();
        if (selectedRow == null) {
            showLabel(bookingStatus, "⚠ Please select a station first.", false);
            return;
        }
        
        if (!selectedRow.isOperational()) {
            showLabel(bookingStatus, "⚠ This station is under construction. Bookings are not available.", false);
            return;
        }

        if (bookingDate.getValue() == null) {
            showLabel(bookingDateError, "⚠ Select a date.", false);
            return;
        }
        
        // Check if date is in past
        if (bookingDate.getValue().isBefore(LocalDate.now())) {
            showLabel(bookingDateError, "⚠ Date cannot be in the past.", false);
            return;
        }

        validateStartTimeLive();
        validateEndTimeLive();
        if (isErrorVisible(startTimeError) || isErrorVisible(endTimeError)) return;

        try {
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm");
            LocalTime start = LocalTime.parse(startTimeField.getText().trim(), fmt);
            LocalTime end = LocalTime.parse(endTimeField.getText().trim(), fmt);
            
            // Check if start time is after end time
            if (!end.isAfter(start)) {
                setFieldError(endTimeField, endTimeError, "End time must be after start time.");
                return;
            }
            
            // Check if booking time is in the past for today's date
            LocalDate selectedDate = bookingDate.getValue();
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime selectedStartDateTime = LocalDateTime.of(selectedDate, start);
            
            if (selectedStartDateTime.isBefore(now)) {
                showLabel(bookingStatus, "⚠ Cannot book a time slot that has already passed.", false);
                return;
            }

            // Check for overlapping booking on this slot
            List<Booking> existing = bookingRepository.findBySlotId(selectedSlot.getSlotId());
            boolean conflict = existing.stream()
                    .filter(b -> b.getStatus() == BookingStatus.CONFIRMED || b.getStatus() == BookingStatus.PENDING)
                    .filter(b -> b.getBookingDate().equals(java.sql.Date.valueOf(bookingDate.getValue())))
                    .anyMatch(b -> start.isBefore(b.getEndtime().toLocalTime()) && end.isAfter(b.getStarttime().toLocalTime()));
            
            if (conflict) {
                showLabel(bookingStatus, "⚠ This slot is already booked for the selected time.", false);
                return;
            }

            double ratePerKwh = selectedSlot.getRatePerKwh();
            double hours = ChronoUnit.MINUTES.between(start, end) / 60.0;
            double powerKw = 7.0;
            double totalKwh = powerKw * hours;
            double totalCost = totalKwh * ratePerKwh;

            ChargingStation station = stationRepository.findById(selectedRow.getId()).orElse(null);
            ChargingSlot slot = chargingSlotRepository.findById(selectedSlot.getSlotId()).orElse(null);
            
            if (station == null || slot == null) {
                showLabel(bookingStatus, "⚠ Station or slot not found.", false);
                return;
            }

            Booking booking = new Booking();
            booking.setCustomer(currentCustomer);
            booking.setStation(station);
            booking.setSlot(slot);
            booking.setBookingDate(java.sql.Date.valueOf(bookingDate.getValue()));
            booking.setStarttime(java.sql.Time.valueOf(start));
            booking.setEndtime(java.sql.Time.valueOf(end));
            booking.setPowerKw(powerKw);
            booking.setTotalKwh(totalKwh);
            booking.setTotalcost(totalCost);
            booking.setStatus(BookingStatus.PENDING);
            booking.setCreateAt(new Date());
            bookingRepository.save(booking);

            PaymentController.setCurrentBooking(booking);
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/payment.fxml"));
            loader.setControllerFactory(springContext::getBean);
            Parent root = loader.load();
            Stage stage = (Stage) searchBar.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Payment");
            stage.centerOnScreen();
            stage.show();

        } catch (DateTimeParseException e) {
            showLabel(bookingStatus, "⚠ Invalid time format.", false);
        } catch (Exception e) {
            e.printStackTrace();
            showLabel(bookingStatus, "⚠ Booking failed: " + e.getMessage(), false);
        }
    }
    
    @FXML
    public void handleDateSelected() {
        LocalDate selectedDate = bookingDate.getValue();
        if (selectedDate != null && selectedDate.isBefore(LocalDate.now())) {
            bookingDate.setValue(null);
            showLabel(bookingDateError, "⚠ Cannot select a past date.", false);
        } else {
            hideLabel(bookingDateError);
        }
    }
  

    // ==================== My Bookings ====================
    private void setupBookingsTable() {
        myBookingIdCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        myBookingStationCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStationName()));
        myBookingDateCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getBookingDate()));
        myBookingStartCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStartTime()));
        myBookingEndCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEndTime()));
        myBookingCostCol.setCellValueFactory(d -> new SimpleStringProperty(String.format("₹%.2f", d.getValue().getCost())));
        myBookingStatusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));
        
        myBookingStatusCol.setCellFactory(col -> new TableCell<BookingRow, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (item.equals("COMPLETED")) {
                        setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");
                    } else if (item.equals("CANCELLED")) {
                        setStyle("-fx-text-fill: #e74c3c;");
                    } else if (item.equals("CONFIRMED")) {
                        setStyle("-fx-text-fill: #3498db;");
                    }
                }
            }
        });
    }
    
    

    @FXML
    public void loadMyBookings() {
        if (currentCustomer == null) return;
        // Use the eager-fetching method
        List<Booking> bookings = bookingRepository.findByCustomerWithStation(currentCustomer);
        List<BookingRow> rows = bookings.stream().map(BookingRow::new).collect(Collectors.toList());
        myBookingsTable.setItems(FXCollections.observableArrayList(rows));
    }

    @FXML
    public void handleCancelBooking() {
        BookingRow selected = myBookingsTable.getSelectionModel().getSelectedItem();
        hideLabel(cancelStatus);
        
        if (selected == null) { showLabel(cancelStatus, "⚠ Select a booking to cancel.", false); return; }
        
        if (selected.getStatus().equals("CANCELLED")) { showLabel(cancelStatus, "⚠ Already cancelled.", false); return; }
        if (selected.getStatus().equals("COMPLETED")) { showLabel(cancelStatus, "⚠ Cannot cancel a completed booking.", false); return; }
        
        // Need to get the actual booking entity to update
        Booking bookingToCancel = bookingRepository.findById(selected.getId()).orElse(null);
        if (bookingToCancel == null) { showLabel(cancelStatus, "⚠ Booking not found.", false); return; }
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Cancel Booking");
        confirm.setHeaderText("Cancel booking #" + selected.getId() + "?");
        confirm.setContentText("This action cannot be undone.");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                bookingToCancel.setStatus(BookingStatus.CANCELLED);
                bookingRepository.save(bookingToCancel);
                loadMyBookings();
                loadCompletedBookings();
                showLabel(cancelStatus, "✓ Booking cancelled successfully.", true);
            }
        });
    }

    // ==================== Feedback ====================
    private void setupFeedbackCombo() {
       
        ratingCombo.setPromptText("Rating (1-5)");
        
        feedbackBookingCombo.setCellFactory(param -> new ListCell<BookingRow>() {
            @Override
            protected void updateItem(BookingRow item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); }
                else { setText("Booking #" + item.getId() + " - " + item.getStationName() + " (" + item.getBookingDate() + ")"); }
            }
        });
        
        feedbackBookingCombo.setButtonCell(new ListCell<BookingRow>() {
            @Override
            protected void updateItem(BookingRow item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText("Select a completed booking"); }
                else { setText("Booking #" + item.getId() + " - " + item.getStationName()); }
            }
        });
    }
    
    private boolean isTimeInPast(LocalDate date, LocalTime time) {
        LocalDateTime selectedDateTime = LocalDateTime.of(date, time);
        LocalDateTime now = LocalDateTime.now();
        return selectedDateTime.isBefore(now);
    }

    private void loadCompletedBookings() {
        if (currentCustomer == null) return;
        
        // Use the eager-fetching method to load station data
        List<Booking> bookings = bookingRepository.findByCustomerWithStation(currentCustomer);
        List<BookingRow> completedBookings = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .filter(b -> !feedbackRepository.findByBooking(b).isPresent())
                .map(BookingRow::new)
                .collect(Collectors.toList());
        
        feedbackBookingCombo.setItems(FXCollections.observableArrayList(completedBookings));
        
        if (completedBookings.isEmpty()) {
            feedbackBookingCombo.setPromptText("No completed bookings available for feedback");
        } else {
            feedbackBookingCombo.setPromptText("Select a completed booking");
        }
    }


    @FXML
    public void handleSubmitFeedback() {
        hideLabel(feedbackStatus);
        
        BookingRow selectedRow = feedbackBookingCombo.getValue();
        if (selectedRow == null) {
            showLabel(feedbackStatus, "⚠ Please select a completed booking.", false);
            return;
        }
        
        Integer rating = ratingCombo.getValue();
        if (rating == null) {
            showLabel(feedbackStatus, "⚠ Please select a rating (1-5).", false);
            return;
        }
        
        String message = feedbackMessageField.getText().trim();
        if (message.isEmpty()) {
            showLabel(feedbackStatus, "⚠ Please enter your feedback message.", false);
            return;
        }
        
        // Use the eager-fetching method to get booking with station loaded
        Optional<Booking> bookingOpt = bookingRepository.findByIdWithStation(selectedRow.getId());
        
        if (!bookingOpt.isPresent()) {
            showLabel(feedbackStatus, "⚠ Booking not found.", false);
            return;
        }
        
        Booking selectedBooking = bookingOpt.get();
        
        if (feedbackRepository.findByBooking(selectedBooking).isPresent()) {
            showLabel(feedbackStatus, "⚠ Feedback already submitted for this booking.", false);
            return;
        }
        
        try {
            Feedback feedback = new Feedback();
            feedback.setBooking(selectedBooking);
            feedback.setCustomerName(currentCustomer.getName());
            // Now the station is loaded via JOIN FETCH, so it's safe to access
            feedback.setStationName(selectedBooking.getStation().getName());
            feedback.setRating(rating);
            feedback.setMessage(message);
            feedback.setFeedbackDate(new Date());
            feedbackRepository.save(feedback);
            
            feedbackBookingCombo.setValue(null);
            ratingCombo.setValue(null);
            feedbackMessageField.clear();
            showLabel(feedbackStatus, "✓ Thank you for your feedback!", true);
            loadCompletedBookings();
            
        } catch (Exception e) {
            showLabel(feedbackStatus, "⚠ Failed to submit feedback: " + e.getMessage(), false);
            e.printStackTrace();
        }
    }
  

    // ==================== Profile ====================
    private void populateProfile() {
        if (currentCustomer == null) return;
        profileCustId.setText(String.valueOf(currentCustomer.getCustId()));
        profileName.setText(currentCustomer.getName() != null ? currentCustomer.getName() : "");
        profileEmail.setText(currentCustomer.getEmail());
        profileRegDate.setText(currentCustomer.getRegistrationDate() != null ? currentCustomer.getRegistrationDate().toString() : "—");
        profileVehicleType.setText(currentCustomer.getVehicleType() != null ? currentCustomer.getVehicleType() : "");
        profileVehicleNum.setText(currentCustomer.getVehicleNum() != null ? currentCustomer.getVehicleNum() : "");
        profileLicense.setText(currentCustomer.getLicense() != null ? currentCustomer.getLicense() : "");
    }

    @FXML public void validateProfileNameLive() {
        String v = profileName.getText().trim();
        if (v.isEmpty() || v.length() < 2) setFieldError(profileName, profileNameError, "Name must be at least 2 characters.");
        else clearFieldError(profileName, profileNameError);
    }
    @FXML public void validateProfileVehicleTypeLive() {
        String v = profileVehicleType.getText().trim();
        if (v.isEmpty()) setFieldError(profileVehicleType, profileVehicleTypeError, "Vehicle type is required.");
        else clearFieldError(profileVehicleType, profileVehicleTypeError);
    }
    @FXML public void validateProfileVehicleNumLive() {
        String v = profileVehicleNum.getText().trim().toUpperCase();
        if (v.isEmpty()) setFieldError(profileVehicleNum, profileVehicleNumError, "Vehicle number is required.");
        else if (!v.matches("^[A-Z]{2}[\\-]?[0-9]{1,2}[\\-]?[A-Z]{1,2}[\\-]?[0-9]{4}$"))
            setFieldError(profileVehicleNum, profileVehicleNumError, "Format: MH-12-AB-1234");
        else clearFieldError(profileVehicleNum, profileVehicleNumError);
    }
    @FXML public void validateProfileLicenseLive() {
        String v = profileLicense.getText().trim();
        if (v.isEmpty() || v.length() < 5) setFieldError(profileLicense, profileLicenseError, "Enter a valid license number.");
        else clearFieldError(profileLicense, profileLicenseError);
    }

    @FXML
    public void handleSaveProfile() {
        validateProfileNameLive(); validateProfileVehicleTypeLive(); validateProfileVehicleNumLive(); validateProfileLicenseLive();
        hideLabel(profileStatus);
        if (isErrorVisible(profileNameError) || isErrorVisible(profileVehicleTypeError) || isErrorVisible(profileVehicleNumError) || isErrorVisible(profileLicenseError)) return;
        try {
            currentCustomer.setName(profileName.getText().trim());
            currentCustomer.setVehicleType(profileVehicleType.getText().trim());
            currentCustomer.setVehicleNum(profileVehicleNum.getText().trim().toUpperCase());
            currentCustomer.setLicense(profileLicense.getText().trim());
            customerRepository.save(currentCustomer);
            welcomeLabel.setText("Welcome, " + currentCustomer.getName() + "!");
            showLabel(profileStatus, "✓ Profile updated successfully.", true);
        } catch (Exception e) { showLabel(profileStatus, "⚠ Update failed: " + e.getMessage(), false); }
    }

    @FXML public void validateCurrentPasswordLive() {
        if (currentPasswordField.getText().isEmpty()) setFieldError(currentPasswordField, currentPasswordError, "Current password is required.");
        else clearFieldError(currentPasswordField, currentPasswordError);
    }
    @FXML public void validateNewPasswordLive() {
        String v = newPasswordField.getText();
        if (v.isEmpty()) setFieldError(newPasswordField, newPasswordError, "New password is required.");
        else if (v.length() < 6) setFieldError(newPasswordField, newPasswordError, "Password must be at least 6 characters.");
        else if (!v.matches(".*[A-Za-z].*")) setFieldError(newPasswordField, newPasswordError, "Must contain at least one letter.");
        else if (!v.matches(".*[0-9].*")) setFieldError(newPasswordField, newPasswordError, "Must contain at least one number.");
        else clearFieldError(newPasswordField, newPasswordError);
        if (!confirmNewPasswordField.getText().isEmpty()) validateConfirmNewPasswordLive();
    }
    @FXML public void validateConfirmNewPasswordLive() {
        String v = confirmNewPasswordField.getText();
        if (v.isEmpty()) setFieldError(confirmNewPasswordField, confirmNewPasswordError, "Please confirm new password.");
        else if (!v.equals(newPasswordField.getText())) setFieldError(confirmNewPasswordField, confirmNewPasswordError, "Passwords do not match.");
        else clearFieldError(confirmNewPasswordField, confirmNewPasswordError);
    }

    @FXML
    public void handleChangePassword() {
        validateCurrentPasswordLive(); validateNewPasswordLive(); validateConfirmNewPasswordLive();
        hideLabel(passwordChangeStatus);
        if (isErrorVisible(currentPasswordError) || isErrorVisible(newPasswordError) || isErrorVisible(confirmNewPasswordError)) return;
        if (!currentPasswordField.getText().equals(currentCustomer.getPassword())) {
            setFieldError(currentPasswordField, currentPasswordError, "Current password is incorrect.");
            return;
        }
        if (newPasswordField.getText().equals(currentCustomer.getPassword())) {
            setFieldError(newPasswordField, newPasswordError, "New password must differ from current.");
            return;
        }
        try {
            currentCustomer.setPassword(newPasswordField.getText());
            customerRepository.save(currentCustomer);
            currentPasswordField.clear(); newPasswordField.clear(); confirmNewPasswordField.clear();
            showLabel(passwordChangeStatus, "✓ Password changed successfully.", true);
        } catch (Exception e) { showLabel(passwordChangeStatus, "⚠ Failed: " + e.getMessage(), false); }
    }

    @FXML
    public void handleLogout() {
        currentCustomer = null;
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/login.fxml"));
            loader.setControllerFactory(springContext::getBean);
            Parent root = loader.load();
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("EV Charge Hub Login");
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }

    // ==================== Helper Methods ====================
    private void setFieldError(Control field, Label lbl, String msg) {
        field.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
        if (lbl != null) { lbl.setText("⚠ " + msg); lbl.setVisible(true); lbl.setManaged(true); }
    }
    private void clearFieldError(Control field, Label lbl) {
        field.setStyle("");
        if (lbl != null) { lbl.setVisible(false); lbl.setManaged(false); }
    }
    private void showLabel(Label lbl, String msg, boolean success) {
        lbl.setText(msg);
        lbl.setStyle(success ? "-fx-text-fill: #27ae60;" : "-fx-text-fill: #e74c3c;");
        lbl.setVisible(true); lbl.setManaged(true);
        new Thread(() -> { try { Thread.sleep(3000); } catch (InterruptedException e) {} Platform.runLater(() -> hideLabel(lbl)); }).start();
    }
    private void hideLabel(Label lbl) { if (lbl != null) { lbl.setVisible(false); lbl.setManaged(false); } }
    private boolean isErrorVisible(Label lbl) { return lbl != null && lbl.isVisible(); }
}