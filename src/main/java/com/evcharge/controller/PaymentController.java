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
import java.time.Duration;
import java.time.LocalTime;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

@Component
public class PaymentController {

    @Autowired private PaymentRepository paymentRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private CouponRepository couponRepository;
    @Autowired private ConfigurableApplicationContext springContext;

    // FXML Components
    @FXML private Label summaryStation, summaryLocation, summaryDate, summaryTime, summaryDuration, summaryPricePerHour;
    @FXML private TextField couponField;
    @FXML private Label couponStatus;
    @FXML private Label amtSubtotal, amtDiscount, amtTotal;
    @FXML private RadioButton rbCash;
    @FXML private ToggleGroup payGroup;
    @FXML private Label payMethodError, paymentStatusLabel;
    @FXML private Button payBtn;

    private static Booking currentBooking;
    private Coupon appliedCoupon = null;
    private double subtotal = 0;
    private double discount = 0;
    private double totalAmount = 0;

    public static void setCurrentBooking(Booking booking) {
        currentBooking = booking;
    }

    @FXML
    public void initialize() {
        if (currentBooking == null) {
            System.out.println("No booking data found!");
            return;
        }

        // Populate booking summary
        ChargingStation station = currentBooking.getStation();
        if (station != null) {
            summaryStation.setText(station.getName());
            summaryLocation.setText(station.getLocation());
        }

        summaryDate.setText(currentBooking.getBookingDate() != null ? 
            currentBooking.getBookingDate().toString() : "—");

        if (currentBooking.getStarttime() != null && currentBooking.getEndtime() != null) {
            summaryTime.setText(currentBooking.getStarttime() + " → " + currentBooking.getEndtime());
            
            long minutes = Duration.between(
                currentBooking.getStarttime().toLocalTime(), 
                currentBooking.getEndtime().toLocalTime()
            ).toMinutes();
            summaryDuration.setText((minutes / 60) + "h " + (minutes % 60) + "m");
        }

        // Get rate from the selected slot
        double rate = 10.0;
        if (currentBooking.getSlot() != null) {
            rate = currentBooking.getSlot().getRatePerKwh();
        } else if (station != null && station.getChargingSlots() != null && !station.getChargingSlots().isEmpty()) {
            rate = station.getChargingSlots().get(0).getRatePerKwh();
        }
        summaryPricePerHour.setText("₹" + rate + "/kWh");

        subtotal = currentBooking.getTotalcost();
        totalAmount = subtotal;
        refreshAmounts();

        // Cash is selected by default
        if (rbCash != null) {
            rbCash.setSelected(true);
        }
    }

    @FXML
    public void validateCouponLive() {
        String code = couponField.getText().trim().toUpperCase();
        if (code.isEmpty()) {
            couponField.setStyle("");
            hideLabel(couponStatus);
            return;
        }
        
        Optional<Coupon> couponOpt = couponRepository.findByCouponCode(code);
        if (couponOpt.isPresent()) {
            Coupon coupon = couponOpt.get();
            // Check if coupon belongs to this station
            if (coupon.getStation() != null && 
                coupon.getStation().getStationId() == currentBooking.getStation().getStationId() &&
                coupon.isValid()) {
                couponField.setStyle("-fx-border-color: #27ae60; -fx-border-width: 1.5;");
            } else {
                couponField.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
            }
        } else {
            couponField.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
        }
    }

    @FXML
    public void handleApplyCoupon() {
        String code = couponField.getText().trim().toUpperCase();
        hideLabel(couponStatus);
        
        if (code.isEmpty()) {
            showLabel(couponStatus, "⚠ Please enter a coupon code.", false);
            return;
        }
        
        Optional<Coupon> couponOpt = couponRepository.findByCouponCode(code);
        if (!couponOpt.isPresent()) {
            showLabel(couponStatus, "⚠ Invalid coupon code.", false);
            couponField.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
            return;
        }
        
        Coupon coupon = couponOpt.get();
        
        // Check if coupon belongs to this station
        if (coupon.getStation() == null || 
            coupon.getStation().getStationId() != currentBooking.getStation().getStationId()) {
            showLabel(couponStatus, "⚠ This coupon is not valid for this station.", false);
            couponField.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
            return;
        }
        
        // Check if coupon is valid
        if (!coupon.isValid()) {
            showLabel(couponStatus, "⚠ This coupon has expired or reached its usage limit.", false);
            couponField.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
            return;
        }
        
        // Check minimum booking amount
        if (subtotal < coupon.getMinBookingAmount()) {
            showLabel(couponStatus, "⚠ Minimum booking amount of ₹" + 
                String.format("%.0f", coupon.getMinBookingAmount()) + " required for this coupon.", false);
            couponField.setStyle("-fx-border-color: #e74c3c; -fx-border-width: 1.5;");
            return;
        }
        
        // Calculate discount
        if (coupon.getDiscountType().equals("PERCENTAGE")) {
            discount = subtotal * (coupon.getDiscountValue() / 100);
        } else {
            discount = coupon.getDiscountValue();
        }
        
        // Ensure discount doesn't exceed subtotal
        if (discount > subtotal) {
            discount = subtotal;
        }
        
        totalAmount = subtotal - discount;
        appliedCoupon = coupon;
        
        couponField.setStyle("-fx-border-color: #27ae60; -fx-border-width: 1.5;");
        showLabel(couponStatus, "✓ Coupon applied! Saved ₹" + String.format("%.0f", discount), true);
        refreshAmounts();
    }

    @FXML
    public void handleRemoveCoupon() {
        discount = 0;
        totalAmount = subtotal;
        appliedCoupon = null;
        couponField.clear();
        couponField.setStyle("");
        hideLabel(couponStatus);
        refreshAmounts();
        showLabel(couponStatus, "Coupon removed.", true);
    }

    private void refreshAmounts() {
        amtSubtotal.setText(String.format("₹%.0f", subtotal));
        if (discount > 0) {
            amtDiscount.setText(String.format("- ₹%.0f", discount));
        } else {
            amtDiscount.setText("₹0");
        }
        amtTotal.setText(String.format("₹%.0f", totalAmount));
    }

    @FXML
    public void handlePayNow() {
        hideLabel(paymentStatusLabel);
        hideLabel(payMethodError);
        
        // Cash is the only payment method
        String method = "Cash";
        
        try {
            // Create payment record
            Payment payment = new Payment();
            payment.setBooking(currentBooking);
            payment.setAmount(totalAmount);
            payment.setPaymentStatus(true);
            payment.setTransactionId(generateTransactionId());
            payment.setPaidAt(new Date());
            paymentRepository.save(payment);
            
            // Update booking status to CONFIRMED
            currentBooking.setStatus(BookingStatus.CONFIRMED);
            currentBooking.setTotalcost(totalAmount);
            
            // Update coupon usage if applied
            if (appliedCoupon != null) {
                appliedCoupon.setUsedCount(appliedCoupon.getUsedCount() + 1);
                couponRepository.save(appliedCoupon);
            }
            
            bookingRepository.save(currentBooking);
            
            // Disable pay button after successful payment
            payBtn.setDisable(true);
            payBtn.setText("✓ Payment Done");
            payBtn.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; " +
                "-fx-font-size: 15px; -fx-font-weight: bold; -fx-background-radius: 8; -fx-padding: 12;");
            
            showLabel(paymentStatusLabel, 
                "✓ Payment successful via " + method + "!\n" +
                "Transaction ID: " + payment.getTransactionId() + "\n" +
                "Amount Paid: ₹" + String.format("%.0f", totalAmount), true);
            
            // Auto redirect to dashboard after 3 seconds
            new Thread(() -> {
                try {
                    Thread.sleep(3000);
                    javafx.application.Platform.runLater(() -> handleBack());
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }).start();
            
        } catch (Exception e) {
            e.printStackTrace();
            showLabel(paymentStatusLabel, "⚠ Payment failed: " + e.getMessage(), false);
        }
    }

    private String generateTransactionId() {
        // Generate a unique transaction ID
        return "TXN" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    @FXML
    public void handleBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/customer_dashboard.fxml"));
            loader.setControllerFactory(springContext::getBean);
            Parent root = loader.load();
            Stage stage = (Stage) payBtn.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Customer Dashboard");
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Helper Methods
    private void showLabel(Label label, String msg, boolean success) {
        label.setText(msg);
        label.setStyle(success ? 
            "-fx-text-fill: #27ae60; -fx-background-color: #eafaf1; -fx-background-radius: 4; -fx-padding: 8 12 8 12;" : 
            "-fx-text-fill: #e74c3c; -fx-background-color: #fdecea; -fx-background-radius: 4; -fx-padding: 8 12 8 12;");
        label.setVisible(true);
        label.setManaged(true);
    }
    
    private void hideLabel(Label label) {
        label.setVisible(false);
        label.setManaged(false);
    }
}