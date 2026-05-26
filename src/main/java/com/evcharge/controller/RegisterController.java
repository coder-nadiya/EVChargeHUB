package com.evcharge.controller;

import com.evcharge.model.*;
import com.evcharge.repository.*;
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
import java.util.Date;

@Component
public class RegisterController {
    @Autowired private CustomerRepository customerRepository;
    @Autowired private StationManagerRepository stationManagerRepository;
    @Autowired private AdminRepository adminRepository;
    @Autowired private ConfigurableApplicationContext springContext;

    @FXML private ComboBox<String> roleComboBox;
    @FXML private Label roleError;
    @FXML private VBox commonFieldsBox, customerFieldsBox, managerFieldsBox, adminFieldsBox;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField, confirmPasswordField;
    @FXML private Label emailError, passwordError, confirmPasswordError;
    @FXML private TextField customerNameField, vehicleTypeField, vehicleNumField, licenseField;
    @FXML private Label customerNameError, vehicleTypeError, vehicleNumError, licenseError;
    @FXML private TextField managerNameField;
    @FXML private Label managerNameError;
    @FXML private Label statusLabel;

    @FXML
    public void initialize() {
        setBoxVisible(commonFieldsBox, false);
        setBoxVisible(customerFieldsBox, false);
        setBoxVisible(managerFieldsBox, false);
        setBoxVisible(adminFieldsBox, false);
    }

    @FXML
    public void handleRoleChange() {
        String role = roleComboBox.getValue();
        clearFieldError(roleComboBox, roleError);
        setBoxVisible(commonFieldsBox, role != null);
        setBoxVisible(customerFieldsBox, "Customer".equals(role));
        setBoxVisible(managerFieldsBox, "Station Manager".equals(role));
        setBoxVisible(adminFieldsBox, "Admin".equals(role));
        clearAllFields();
    }

    @FXML public void validateEmailLive() {
        String v = emailField.getText().trim();
        if (v.isEmpty()) setFieldError(emailField, emailError, "Email is required.");
        else if (!v.matches("^[\\w.+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}$")) setFieldError(emailField, emailError, "Enter a valid email.");
        else clearFieldError(emailField, emailError);
    }
    @FXML public void validatePasswordLive() {
        String v = passwordField.getText();
        if (v.isEmpty()) setFieldError(passwordField, passwordError, "Password is required.");
        else if (v.length() < 6) setFieldError(passwordField, passwordError, "Password must be at least 6 characters.");
        else if (!v.matches(".*[A-Za-z].*")) setFieldError(passwordField, passwordError, "Must contain at least one letter.");
        else if (!v.matches(".*[0-9].*")) setFieldError(passwordField, passwordError, "Must contain at least one number.");
        else clearFieldError(passwordField, passwordError);
        if (!confirmPasswordField.getText().isEmpty()) validateConfirmPasswordLive();
    }
    @FXML public void validateConfirmPasswordLive() {
        String v = confirmPasswordField.getText();
        if (v.isEmpty()) setFieldError(confirmPasswordField, confirmPasswordError, "Please confirm your password.");
        else if (!v.equals(passwordField.getText())) setFieldError(confirmPasswordField, confirmPasswordError, "Passwords do not match.");
        else clearFieldError(confirmPasswordField, confirmPasswordError);
    }
    @FXML public void validateCustomerNameLive() {
        String v = customerNameField.getText().trim();
        if (v.isEmpty() || v.length() < 2) setFieldError(customerNameField, customerNameError, "Name must be at least 2 characters.");
        else clearFieldError(customerNameField, customerNameError);
    }
    @FXML public void validateVehicleTypeLive() {
        String v = vehicleTypeField.getText().trim();
        if (v.isEmpty()) setFieldError(vehicleTypeField, vehicleTypeError, "Vehicle type is required.");
        else clearFieldError(vehicleTypeField, vehicleTypeError);
    }
    @FXML public void validateVehicleNumLive() {
        String v = vehicleNumField.getText().trim().toUpperCase();
        if (v.isEmpty()) setFieldError(vehicleNumField, vehicleNumError, "Vehicle number is required.");
        else if (!v.matches("^[A-Z]{2}[\\-]?[0-9]{1,2}[\\-]?[A-Z]{1,2}[\\-]?[0-9]{4}$")) setFieldError(vehicleNumField, vehicleNumError, "Format: MH-12-AB-1234");
        else clearFieldError(vehicleNumField, vehicleNumError);
    }
    @FXML public void validateLicenseLive() {
        String v = licenseField.getText().trim();
        if (v.isEmpty() || v.length() < 5) setFieldError(licenseField, licenseError, "Enter a valid license number.");
        else clearFieldError(licenseField, licenseError);
    }
    @FXML public void validateManagerNameLive() {
        String v = managerNameField.getText().trim();
        if (v.isEmpty() || v.length() < 2) setFieldError(managerNameField, managerNameError, "Name must be at least 2 characters.");
        else clearFieldError(managerNameField, managerNameError);
    }

    @FXML
    public void handleRegister() {
        hideLabel(statusLabel);
        String role = roleComboBox.getValue();
        if (role == null) { setFieldError(roleComboBox, roleError, "Select a role."); return; }
        validateEmailLive(); validatePasswordLive(); validateConfirmPasswordLive();
        switch (role) {
            case "Customer" -> {
                validateCustomerNameLive(); validateVehicleTypeLive(); validateVehicleNumLive(); validateLicenseLive();
                if (isErrorVisible(customerNameError) || isErrorVisible(vehicleTypeError) || isErrorVisible(vehicleNumError) || isErrorVisible(licenseError)) return;
            }
            case "Station Manager" -> { validateManagerNameLive(); if (isErrorVisible(managerNameError)) return; }
            case "Admin" -> {}
        }
        if (isErrorVisible(emailError) || isErrorVisible(passwordError) || isErrorVisible(confirmPasswordError)) return;
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        if (customerRepository.findByEmail(email).isPresent() || stationManagerRepository.findByEmail(email).isPresent() || adminRepository.findByEmail(email).isPresent()) {
            setFieldError(emailField, emailError, "Email already exists."); return;
        }
        try {
            switch (role) {
                case "Customer" -> {
                    Customer c = new Customer();
                    c.setName(customerNameField.getText().trim());
                    c.setEmail(email); c.setPassword(password);
                    c.setVehicleType(vehicleTypeField.getText().trim());
                    c.setVehicleNum(vehicleNumField.getText().trim().toUpperCase());
                    c.setLicense(licenseField.getText().trim());
                    c.setRegistrationDate(new Date());
                    customerRepository.save(c);
                }
                case "Station Manager" -> {
                    StationManager sm = new StationManager();
                    sm.setName(managerNameField.getText().trim());
                    sm.setEmail(email); sm.setPassword(password);
                    stationManagerRepository.save(sm);
                }
                case "Admin" -> {
                    Admin a = new Admin();
                    a.setEmail(email); a.setPassword(password);
                    a.setLastLogin(new Date());
                    adminRepository.save(a);
                }
            }
            showStatus("✓ Account created! Please login.", true);
            new Thread(() -> { try { Thread.sleep(1500); } catch (InterruptedException ignored) {} javafx.application.Platform.runLater(this::backToLogin); }).start();
        } catch (Exception e) { e.printStackTrace(); showStatus("⚠ Registration failed: " + e.getMessage(), false); }
    }

    @FXML public void backToLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/login.fxml"));
            loader.setControllerFactory(springContext::getBean);
            Parent root = loader.load();
            Stage stage = (Stage) emailField.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("EV Charge Hub — Login");
            stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void setBoxVisible(VBox box, boolean visible) { box.setVisible(visible); box.setManaged(visible); }
    private void clearAllFields() {
        for (TextField f : new TextField[]{customerNameField, vehicleTypeField, vehicleNumField, licenseField, managerNameField})
            { f.clear(); f.setStyle(""); }
        for (Label l : new Label[]{customerNameError, vehicleTypeError, vehicleNumError, licenseError, managerNameError})
            { l.setVisible(false); l.setManaged(false); }
    }
    private void setFieldError(Control field, Label lbl, String msg) {
        field.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
        if (lbl != null && msg != null) { lbl.setText("⚠ " + msg); lbl.setVisible(true); lbl.setManaged(true); }
    }
    private void clearFieldError(Control field, Label lbl) {
        field.setStyle("");
        if (lbl != null) { lbl.setVisible(false); lbl.setManaged(false); }
    }
    private void showStatus(String msg, boolean success) {
        statusLabel.setText(msg);
        statusLabel.setStyle(success ? "-fx-text-fill: #27ae60; -fx-background-color: #eafaf1; -fx-background-radius: 4; -fx-padding: 6 10;" : "-fx-text-fill: #e74c3c; -fx-background-color: #fdecea; -fx-background-radius: 4; -fx-padding: 6 10;");
        statusLabel.setVisible(true); statusLabel.setManaged(true);
    }
    private void hideLabel(Label lbl) { lbl.setVisible(false); lbl.setManaged(false); }
    private boolean isErrorVisible(Label lbl) { return lbl != null && lbl.isVisible(); }
}