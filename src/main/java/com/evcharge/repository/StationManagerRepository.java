package com.evcharge.repository;

import com.evcharge.model.StationManager;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface StationManagerRepository extends JpaRepository<StationManager, Integer> {

    // Find station manager by email (used for login)
    Optional<StationManager> findByEmail(String email);
    
    // Check if email already exists
    boolean existsByEmail(String email);
    
    // Find station manager by name
    List<StationManager> findByNameContainingIgnoreCase(String name);
    
    // Find station managers who have an assigned station
    @Query("SELECT sm FROM StationManager sm WHERE sm.assignedStation IS NOT NULL")
    List<StationManager> findManagersWithAssignedStation();
    
    // Find station managers who don't have an assigned station
    @Query("SELECT sm FROM StationManager sm WHERE sm.assignedStation IS NULL")
    List<StationManager> findManagersWithoutStation();
    
    // Find station manager by assigned station ID
    @Query("SELECT sm FROM StationManager sm WHERE sm.assignedStation.stationId = :stationId")
    Optional<StationManager> findByAssignedStationId(int stationId);
}