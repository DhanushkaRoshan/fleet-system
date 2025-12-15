package com.fleet.dto;

import com.fleet.domain.Schedule;
import java.math.BigDecimal;
import java.util.List;

public record DashboardView(
        long activeVehicles,
        long activeEmployees,
        long activeDrivers,
        long tripsInProgress,
        BigDecimal fleetValue,
        BigDecimal spendThisMonth,
        BigDecimal spendPreviousMonth,
        List<ExpiryAlert> alerts,
        List<Schedule> upcomingTrips,
        List<String> monthLabels,
        List<BigDecimal> monthTotals,
        List<String> costCategoryLabels,
        List<BigDecimal> costCategoryTotals) {

    public List<Integer> monthPercents() {
        return asPercentages(monthTotals);
    }

    public List<Integer> categoryPercents() {
        return asPercentages(costCategoryTotals);
    }

    public BigDecimal categoryGrandTotal() {
        return costCategoryTotals.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static List<Integer> asPercentages(List<BigDecimal> values) {
        BigDecimal max = values.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        if (max.signum() == 0) {
            return values.stream().map(v -> 0).toList();
        }
        return values.stream()
                .map(v -> v.multiply(BigDecimal.valueOf(100))
                        .divide(max, 0, java.math.RoundingMode.HALF_UP)
                        .intValue())
                .toList();
    }

    public BigDecimal spendChangePercent() {
        if (spendPreviousMonth == null || spendPreviousMonth.signum() == 0) {
            return null;
        }
        return spendThisMonth.subtract(spendPreviousMonth)
                .multiply(BigDecimal.valueOf(100))
                .divide(spendPreviousMonth, 1, java.math.RoundingMode.HALF_UP);
    }
}
