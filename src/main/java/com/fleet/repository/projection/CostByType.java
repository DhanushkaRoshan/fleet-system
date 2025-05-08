package com.fleet.repository.projection;

import com.fleet.domain.MaintenanceType;
import java.math.BigDecimal;

/** Aggregate row for the "spend by category" report. */
public interface CostByType {
    MaintenanceType getType();

    long getEntryCount();

    BigDecimal getTotal();
}
