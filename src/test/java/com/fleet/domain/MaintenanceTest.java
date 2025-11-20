package com.fleet.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MaintenanceTest {

    private static Maintenance record(String qty, String price, String discount) {
        Maintenance m = new Maintenance();
        m.setQuantity(new BigDecimal(qty));
        m.setUnitPrice(new BigDecimal(price));
        m.setDiscount(new BigDecimal(discount));
        m.recalculateTotal();
        return m;
    }

    @Test
    @DisplayName("total is quantity x unit price, less the discount")
    void computesLineTotal() {
        assertThat(record("2", "9000.00", "1000.00").getTotalPrice())
                .isEqualByComparingTo("17000.00");
    }

    @Test
    @DisplayName("fractional quantities (litres of fuel) keep two decimal places")
    void handlesFractionalQuantities() {
        assertThat(record("42.50", "348.00", "0").getTotalPrice())
                .isEqualByComparingTo("14790.00");
    }

    @Test
    @DisplayName("a discount larger than the line never produces a negative total")
    void clampsAtZero() {
        assertThat(record("1", "500.00", "900.00").getTotalPrice()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("null money fields are treated as zero rather than throwing")
    void toleratesNulls() {
        Maintenance m = new Maintenance();
        m.setQuantity(null);
        m.setUnitPrice(null);
        m.setDiscount(null);
        m.recalculateTotal();
        assertThat(m.getTotalPrice()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("only insurance and licence entries carry a renewal date")
    void expiryAppliesToRenewalsOnly() {
        assertThat(MaintenanceType.INSURANCE.hasExpiry()).isTrue();
        assertThat(MaintenanceType.LICENCE.hasExpiry()).isTrue();
        assertThat(MaintenanceType.FUEL.hasExpiry()).isFalse();
        assertThat(MaintenanceType.SERVICE.hasExpiry()).isFalse();
    }
}
