package com.fleet.repository.projection;

import com.fleet.domain.MaintenanceType;
import java.math.BigDecimal;

public interface CostByType {
    MaintenanceType getType();

    long getEntryCount();

    BigDecimal getTotal();
}
