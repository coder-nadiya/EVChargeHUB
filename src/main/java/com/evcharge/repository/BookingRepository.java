package com.evcharge.repository;

import com.evcharge.model.Booking;
import com.evcharge.model.BookingStatus;
import com.evcharge.model.ChargingStation;
import com.evcharge.model.Customer;
import com.evcharge.model.ChargingSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Integer> {
    
    List<Booking> findByCustomer(Customer customer);
    List<Booking> findByCustomerOrderByBookingDateDesc(Customer customer);
    List<Booking> findByStation(ChargingStation station);
    List<Booking> findBySlot(ChargingSlot slot);
    
    @Query("SELECT b FROM Booking b WHERE b.slot.slotId = :slotId")
    List<Booking> findBySlotId(@Param("slotId") int slotId);
    
    // Find expired bookings with eager fetch
    @Query("SELECT b FROM Booking b JOIN FETCH b.station WHERE b.status = :status AND b.endtime < :currentTime AND b.bookingDate <= :today")
    List<Booking> findExpiredBookings(@Param("status") BookingStatus status, 
                                       @Param("currentTime") java.sql.Time currentTime,
                                       @Param("today") java.sql.Date today);
    
    // Eager fetch for station bookings with customer
    @Query("SELECT b FROM Booking b JOIN FETCH b.customer WHERE b.station = :station")
    List<Booking> findByStationWithCustomer(@Param("station") ChargingStation station);
    
    // Eager fetch for customer bookings with station
    @Query("SELECT b FROM Booking b JOIN FETCH b.station WHERE b.customer = :customer")
    List<Booking> findByCustomerWithStation(@Param("customer") Customer customer);
    
    // Eager fetch for all bookings with details
    @Query("SELECT b FROM Booking b JOIN FETCH b.customer JOIN FETCH b.station")
    List<Booking> findAllWithDetails();
    
    // Eager fetch single booking with station
    @Query("SELECT b FROM Booking b JOIN FETCH b.station WHERE b.bookingId = :bookingId")
    Optional<Booking> findByIdWithStation(@Param("bookingId") int bookingId);
}