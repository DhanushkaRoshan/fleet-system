package com.fleet.dto;

import com.fleet.domain.Schedule;
import java.math.BigDecimal;
import java.util.List;

/** Everything the dashboard renders, assembled in one service call. */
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

    /**
     * Bar heights for the 12-month trend, as whole percentages of the tallest month.
     * Computed here so the template can stay free of arithmetic.
     */
    public List<Integer> monthPercents() {
        return asPercentages(monthTotals);
    }

    /** Bar widths for the spend-by-category breakdown. */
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

    /** Month-on-month change as a percentage, or null when there is no baseline. */
    public BigDecimal spendChangePercent() {
        if (spendPreviousMonth == null || spendPreviousMonth.signum() == 0) {
            return null;
        }
        return spendThisMonth.subtract(spendPreviousMonth)
                .multiply(BigDecimal.valueOf(100))
                .divide(spendPreviousMonth, 1, java.math.RoundingMode.HALF_UP);
    }
}
