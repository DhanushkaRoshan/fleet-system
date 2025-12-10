package com.fleet.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MaintenanceTypeTest {

    @Test
    @DisplayName("insurance and licence types have expiry")
    void expiryTypes() {
        assertThat(MaintenanceType.INSURANCE.hasExpiry()).isTrue();
        assertThat(MaintenanceType.LICENCE.hasExpiry()).isTrue();
    }

    @Test
    @DisplayName("service, repair, accident, fuel, accessory types do not have expiry")
    void nonExpiryTypes() {
        assertThat(MaintenanceType.SERVICE.hasExpiry()).isFalse();
        assertThat(MaintenanceType.REPAIR.hasExpiry()).isFalse();
        assertThat(MaintenanceType.ACCIDENT.hasExpiry()).isFalse();
        assertThat(MaintenanceType.FUEL.hasExpiry()).isFalse();
        assertThat(MaintenanceType.ACCESSORY.hasExpiry()).isFalse();
    }

    @Test
    @DisplayName("each type has a human-readable label")
    void labelsPresent() {
        for (MaintenanceType type : MaintenanceType.values()) {
            assertThat(type.getLabel()).isNotBlank();
        }
    }
}
