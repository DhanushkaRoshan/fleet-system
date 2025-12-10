package com.fleet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleet.domain.Maintenance;
import com.fleet.domain.MaintenanceType;
import com.fleet.domain.RecordStatus;
import com.fleet.domain.Vehicle;
import com.fleet.dto.MaintenanceForm;
import com.fleet.repository.AccessoryRepository;
import com.fleet.repository.MaintenanceRepository;
import com.fleet.repository.VendorRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MaintenanceServiceTest {

    @Mock MaintenanceRepository maintenance;
    @Mock AccessoryRepository accessories;
    @Mock VendorRepository vendors;
    @Mock VehicleService vehicleService;
    @Mock ActivityLogService activity;

    @InjectMocks MaintenanceService service;

    private MaintenanceForm newForm() {
        MaintenanceForm f = new MaintenanceForm();
        f.setVehicleId(1L);
        f.setType(MaintenanceType.SERVICE);
        f.setQuantity(BigDecimal.ONE);
        f.setUnitPrice(new BigDecimal("5000"));
        f.setDiscount(BigDecimal.ZERO);
        f.setPerformedOn(LocalDate.now().minusDays(1));
        return f;
    }

    private void withVehicle() {
        Vehicle v = new Vehicle();
        v.setId(1L);
        v.setRegistrationNumber("WP NA-1234");
        when(vehicleService.get(1L)).thenReturn(v);
    }

    @Test
    @DisplayName("a future maintenance date is refused")
    void rejectsFutureDate() {
        MaintenanceForm f = newForm();
        f.setPerformedOn(LocalDate.now().plusDays(1));

        assertThatThrownBy(() -> service.save(f))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("future");

        verify(maintenance, never()).save(any());
    }

    @Test
    @DisplayName("insurance entries require an expiry date")
    void insuranceNeedsExpiry() {
        MaintenanceForm f = newForm();
        f.setType(MaintenanceType.INSURANCE);
        f.setExpiresOn(null);

        assertThatThrownBy(() -> service.save(f))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("renewal date");
    }

    @Test
    @DisplayName("licence entries require an expiry date")
    void licenceNeedsExpiry() {
        MaintenanceForm f = newForm();
        f.setType(MaintenanceType.LICENCE);
        f.setExpiresOn(null);

        assertThatThrownBy(() -> service.save(f))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("renewal date");
    }

    @Test
    @DisplayName("service entries do not require an expiry date")
    void serviceDoesNotNeedExpiry() {
        withVehicle();
        MaintenanceForm f = newForm();
        f.setType(MaintenanceType.SERVICE);
        f.setExpiresOn(null);
        when(maintenance.save(any(Maintenance.class))).thenAnswer(i -> i.getArgument(0));

        Maintenance saved = service.save(f);

        assertThat(saved.getExpiresOn()).isNull();
    }

    @Test
    @DisplayName("expiry is cleared for non-expiry types even if submitted")
    void clearExpiryForNonExpiryTypes() {
        withVehicle();
        MaintenanceForm f = newForm();
        f.setType(MaintenanceType.REPAIR);
        f.setExpiresOn(LocalDate.now().plusYears(1));
        when(maintenance.save(any(Maintenance.class))).thenAnswer(i -> i.getArgument(0));

        Maintenance saved = service.save(f);

        assertThat(saved.getExpiresOn()).isNull();
    }

    @Test
    @DisplayName("deleting a maintenance record is a soft delete")
    void deleteIsSoft() {
        Maintenance m = new Maintenance();
        m.setId(1L);
        m.setType(MaintenanceType.SERVICE);
        when(maintenance.findById(1L)).thenReturn(Optional.of(m));

        service.delete(1L);

        assertThat(m.getStatus()).isEqualTo(RecordStatus.DELETED);
        verify(maintenance, never()).delete(any());
    }

    @Test
    @DisplayName("getting a non-existent maintenance record throws NotFoundException")
    void throwsOnMissing() {
        when(maintenance.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("saving a maintenance record updates the vehicle odometer")
    void updatesOdometer() {
        withVehicle();
        MaintenanceForm f = newForm();
        f.setOdometerKm(75000);
        when(maintenance.save(any(Maintenance.class))).thenAnswer(i -> i.getArgument(0));

        service.save(f);

        verify(vehicleService).recordOdometer(1L, 75000);
    }
}
