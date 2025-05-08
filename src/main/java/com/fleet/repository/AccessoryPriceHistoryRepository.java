package com.fleet.repository;

import com.fleet.domain.AccessoryPriceHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccessoryPriceHistoryRepository extends JpaRepository<AccessoryPriceHistory, Long> {
    List<AccessoryPriceHistory> findByAccessoryIdOrderByEffectiveFromDesc(Long accessoryId);
}
