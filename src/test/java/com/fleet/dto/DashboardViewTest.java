package com.fleet.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DashboardViewTest {

    private static DashboardView view(List<BigDecimal> months, BigDecimal thisMonth, BigDecimal lastMonth) {
        return new DashboardView(0, 0, 0, 0, BigDecimal.ZERO, thisMonth, lastMonth,
                List.of(), List.of(), List.of(), months, List.of(), List.of());
    }

    private static List<BigDecimal> amounts(String... values) {
        return java.util.Arrays.stream(values).map(BigDecimal::new).toList();
    }

    @Test
    @DisplayName("bar heights are scaled against the tallest month")
    void scalesBarsToTheMaximum() {
        DashboardView v = view(amounts("0", "50", "100", "25"), BigDecimal.ZERO, BigDecimal.ZERO);
        assertThat(v.monthPercents()).containsExactly(0, 50, 100, 25);
    }

    @Test
    @DisplayName("a fleet with no spend at all yields flat bars, not a divide-by-zero")
    void handlesAllZeroes() {
        DashboardView v = view(amounts("0", "0", "0"), BigDecimal.ZERO, BigDecimal.ZERO);
        assertThat(v.monthPercents()).containsExactly(0, 0, 0);
    }

    @Test
    @DisplayName("month-on-month change is a percentage of the previous month")
    void computesChange() {
        DashboardView v = view(List.of(), new BigDecimal("150"), new BigDecimal("100"));
        assertThat(v.spendChangePercent()).isEqualByComparingTo("50.0");
    }

    @Test
    @DisplayName("with nothing spent last month there is no percentage to report")
    void noBaselineMeansNoChange() {
        DashboardView v = view(List.of(), new BigDecimal("150"), BigDecimal.ZERO);
        assertThat(v.spendChangePercent()).isNull();
    }
}
