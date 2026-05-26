package com.evcharge.controller;

import com.evcharge.model.*;
import com.evcharge.repository.*;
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
import java.util.Optional;

@Component
public class LoginController {
    @Autowired private CustomerRepository customerRepository;
    @Autowired private AdminRepository adminRepository;
    @Autowired private StationManagerRepository stationManagerRepository;
    @Autowired private ConfigurableApplicationContext springContext;

    @FXML private ComboBox<String> roleComboBox;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label roleError, emailError, passwordError, generalError;

    @FXML public void handleRoleChange() { clearFieldError(roleComboBox, roleError); }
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
        else clearFieldError(passwordField, passwordError);
    }

    @FXML
    public void handleLogin() {
        if (roleComboBox.getValue() == null) setFieldError(roleComboBox, roleError, "Select a role.");
        else clearFieldError(roleComboBox, roleError);
        validateEmailLive(); validatePasswordLive();
        hideLabel(generalError);
        if (isErrorVisible(roleError) || isErrorVisible(emailError) || isErrorVisible(passwordError)) return;
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String role = roleComboBox.getValue();
        try {
            switch (role) {
                case "Customer" -> {
                    Optional<Customer> customer = customerRepository.findByEmail(email);
                    if (customer.isPresent() && customer.get().getPassword().equals(password)) {
                        CustomerDashboardController.setCurrentCustomer(customer.get());
                        loadScene("/view/customer_dashboard.fxml", "Customer Dashboard");
                    } else { showGeneralError("Invalid email/password for Customer."); markWrongCredentials(); }
                }
                case "Station Manager" -> {
                    Optional<StationManager> manager = stationManagerRepository.findByEmail(email);
                    if (manager.isPresent() && manager.get().getPassword().equals(password)) {
                        StationManagerDashboardController.setCurrentManager(manager.get());
                        loadScene("/view/manager_dashboard.fxml", "Manager Dashboard");
                    } else { showGeneralError("Invalid email/password for Station Manager."); markWrongCredentials(); }
                }
                case "Admin" -> {
                    Optional<Admin> admin = adminRepository.findByEmail(email);
                    if (admin.isPresent() && admin.get().getPassword().equals(password)) {
                        AdminDashboardController.setCurrentAdmin(admin.get());
                        loadScene("/view/admin_panel.fxml", "Admin Panel");
                    } else {
                        showGeneralError("Invalid email or password for Admin.");
                        markWrongCredentials();
                    }
                }
                }
        } catch (Exception e) { e.printStackTrace(); showGeneralError("Login error: " + e.getMessage()); }
    }

    @FXML private void handleRegister() { loadScene("/view/register.fxml", "Create New Account"); }

    private void loadScene(String fxmlPath, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            loader.setControllerFactory(springContext::getBean);
            Parent root = loader.load();
            Stage stage = (Stage) emailField.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle(title);
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) { e.printStackTrace(); showGeneralError("Could not load screen: " + fxmlPath); }
    }

    private void markWrongCredentials() { setFieldError(emailField, null, null); setFieldError(passwordField, null, null); }
    private void setFieldError(Control field, Label lbl, String msg) {
        field.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
        if (lbl != null && msg != null) { lbl.setText("⚠ " + msg); lbl.setVisible(true); lbl.setManaged(true); }
    }
    private void clearFieldError(Control field, Label lbl) {
        field.setStyle("");
        if (lbl != null) { lbl.setVisible(false); lbl.setManaged(false); }
    }
    private void showGeneralError(String msg) { generalError.setText("⚠ " + msg); generalError.setVisible(true); generalError.setManaged(true); }
    private void hideLabel(Label lbl) { lbl.setVisible(false); lbl.setManaged(false); }
    private boolean isErrorVisible(Label lbl) { return lbl != null && lbl.isVisible(); }
}