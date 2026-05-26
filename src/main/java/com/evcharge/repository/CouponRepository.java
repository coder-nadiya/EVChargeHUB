package com.evcharge.repository;

import com.evcharge.model.ChargingStation;
import com.evcharge.model.Coupon;
import com.evcharge.model.StationManager;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, Integer> {
    
    Optional<Coupon> findByCouponCode(String couponCode);
    
    List<Coupon> findByStation(ChargingStation station);
    
    List<Coupon> findByCreatedBy(StationManager manager);
    
    @Query("SELECT c FROM Coupon c WHERE c.station = :station AND c.isActive = true AND c.usedCount < c.usageLimit AND (c.validUntil IS NULL OR c.validUntil >= CURRENT_DATE)")
    List<Coupon> findActiveCouponsByStation(ChargingStation station);
}