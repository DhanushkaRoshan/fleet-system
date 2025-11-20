package com.fleet.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AccessoryTest {

    @Test
    @DisplayName("the standing discount comes off the unit price")
    void appliesDiscount() {
        Accessory a = new Accessory();
        a.setUnitPrice(new BigDecimal("42500.00"));
        a.setDiscount(new BigDecimal("10.00"));
        assertThat(a.netUnitPrice()).isEqualByComparingTo("38250.00");
    }

    @Test
    @DisplayName("no discount leaves the price untouched")
    void zeroDiscountIsANoOp() {
        Accessory a = new Accessory();
        a.setUnitPrice(new BigDecimal("1980.00"));
        a.setDiscount(BigDecimal.ZERO);
        assertThat(a.netUnitPrice()).isEqualByComparingTo("1980.00");
    }
}
