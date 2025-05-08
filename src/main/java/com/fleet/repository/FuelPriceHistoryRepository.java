package com.fleet.repository;

import com.fleet.domain.FuelPriceHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FuelPriceHistoryRepository extends JpaRepository<FuelPriceHistory, Long> {
    List<FuelPriceHistory> findByFuelTypeIdOrderByEffectiveFromDesc(Long fuelTypeId);
}
