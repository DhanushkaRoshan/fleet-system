package com.fleet.repository.projection;

import java.math.BigDecimal;

public interface CostByVehicle {
    Long getVehicleId();

    String getRegistrationNumber();

    long getEntryCount();

    BigDecimal getTotal();
}
