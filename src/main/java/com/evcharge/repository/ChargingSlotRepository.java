package com.evcharge.repository;

import com.evcharge.model.ChargingSlot;
import com.evcharge.model.ChargingStation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ChargingSlotRepository extends JpaRepository<ChargingSlot, Integer> {
    List<ChargingSlot> findByStation(ChargingStation station);
    Optional<ChargingSlot> findById(int slotId);
}