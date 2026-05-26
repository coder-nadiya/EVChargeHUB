package com.evcharge.service;

import com.evcharge.model.Booking;
import com.evcharge.model.BookingStatus;
import com.evcharge.repository.BookingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Time;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@EnableScheduling
public class BookingStatusService {

    @Autowired
    private BookingRepository bookingRepository;

    // Run every minute to check for expired bookings
    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void updateExpiredBookings() {
        LocalTime now = LocalTime.now();
        LocalDate today = LocalDate.now();
        
        List<Booking> expiredBookings = bookingRepository.findExpiredBookings(
            BookingStatus.CONFIRMED,
            Time.valueOf(now),
            Date.valueOf(today)
        );
        
        for (Booking booking : expiredBookings) {
            booking.setStatus(BookingStatus.COMPLETED);
            bookingRepository.save(booking);
            System.out.println("Booking #" + booking.getBookingId() + " marked as COMPLETED");
        }
    }
}