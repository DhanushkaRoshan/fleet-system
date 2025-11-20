package com.fleet.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VehicleTest {

    private static Vehicle vehicle(String price, String depreciation, LocalDate registered) {
        Vehicle v = new Vehicle();
        v.setRegistrationNumber("WP NA-1234");
        v.setPurchasePrice(price == null ? null : new BigDecimal(price));
        v.setDepreciationPerYear(depreciation == null ? null : new BigDecimal(depreciation));
        v.setRegisteredOn(registered);
        return v;
    }

    @Test
    @DisplayName("book value drops by the yearly percentage for each full year owned")
    void depreciatesOverTime() {
        Vehicle v = vehicle("1000000", "10", LocalDate.now().minusYears(3));
        // 3 years x 10% of 1,000,000 = 300,000 written off
        assertThat(v.currentBookValue()).isEqualByComparingTo("700000");
    }

    @Test
    @DisplayName("book value never falls below zero, however old the vehicle")
    void neverGoesNegative() {
        Vehicle v = vehicle("100000", "25", LocalDate.now().minusYears(40));
        assertThat(v.currentBookValue()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("without a depreciation rate the purchase price stands")
    void fallsBackToPurchasePrice() {
        assertThat(vehicle("500000", null, LocalDate.now().minusYears(5)).currentBookValue())
                .isEqualByComparingTo("500000");
    }

    @Test
    @DisplayName("a vehicle with no purchase price has no book value")
    void noPriceMeansNoValue() {
        assertThat(vehicle(null, "10", LocalDate.now()).currentBookValue()).isNull();
    }

    @Test
    @DisplayName("display name folds in the make and model when they are known")
    void buildsDisplayName() {
        Vehicle v = vehicle("1", "1", LocalDate.now());
        assertThat(v.displayName()).isEqualTo("WP NA-1234");
        v.setMake("Tata");
        v.setModel("LP 1512");
        assertThat(v.displayName()).isEqualTo("WP NA-1234 (Tata LP 1512)");
    }
}
