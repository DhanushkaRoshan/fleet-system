package com.fleet.dto;

import com.fleet.repository.projection.CostByType;
import com.fleet.repository.projection.CostByVehicle;
import java.math.BigDecimal;
import java.util.List;

public record SpendReport(
        ReportFilter filter,
        BigDecimal total,
        List<CostByType> byType,
        List<CostByVehicle> byVehicle) {

    public boolean isEmpty() {
        return byType.isEmpty() && byVehicle.isEmpty();
    }
}
