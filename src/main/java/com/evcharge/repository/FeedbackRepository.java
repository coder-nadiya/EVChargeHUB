package com.evcharge.repository;

import com.evcharge.model.Booking;
import com.evcharge.model.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface FeedbackRepository extends JpaRepository<Feedback, Integer> {
    Optional<Feedback> findByBooking(Booking booking);
    List<Feedback> findByCustomerName(String customerName);
    List<Feedback> findByStationName(String stationName);
}