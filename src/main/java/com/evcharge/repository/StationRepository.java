package com.evcharge.repository;

import com.evcharge.model.ChargingStation;
import com.evcharge.model.StationManager;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface StationRepository extends JpaRepository<ChargingStation, Integer> {
    List<ChargingStation> findByLocation(String location);
    List<ChargingStation> findByIsOperational(boolean isOperational);
    
    @Query("SELECT s FROM ChargingStation s LEFT JOIN FETCH s.chargingSlots")
    List<ChargingStation> findAllWithSlots();
    
    // Add this method - find stations by manager
    List<ChargingStation> findByManager(StationManager manager);
    
    
    
}