package com.fleet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleet.domain.Organization;
import com.fleet.domain.RecordStatus;
import com.fleet.domain.Vehicle;
import com.fleet.dto.VehicleForm;
import com.fleet.repository.CategoryRepository;
import com.fleet.repository.FuelTypeRepository;
import com.fleet.repository.OrganizationRepository;
import com.fleet.repository.VehicleRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
import java.util.List;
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
class VehicleServiceTest {

    @Mock VehicleRepository vehicles;
    @Mock CategoryRepository categories;
    @Mock FuelTypeRepository fuelTypes;
    @Mock OrganizationRepository organizations;
    @Mock ActivityLogService activity;

    @InjectMocks VehicleService service;

    private static VehicleForm newForm() {
        VehicleForm f = new VehicleForm();
        f.setRegistrationNumber("WP NA-1234");
        f.setMake("Toyota");
        f.setModel("Hiace");
        f.setActive(true);
        return f;
    }

    private void withOrganization() {
        Organization org = new Organization();
        org.setId(1L);
        when(organizations.findAll()).thenReturn(List.of(org));
    }

    @Test
    @DisplayName("a duplicate registration number is refused on create")
    void rejectsDuplicateRegistration() {
        when(vehicles.existsByRegistrationNumberIgnoreCase("WP NA-1234")).thenReturn(true);

        assertThatThrownBy(() -> service.save(newForm()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already registered");

        verify(vehicles, never()).save(any());
    }

    @Test
    @DisplayName("a duplicate registration number on edit is refused when it belongs to another vehicle")
    void rejectsDuplicateRegistrationOnEdit() {
        VehicleForm f = newForm();
        f.setId(5L);
        when(vehicles.existsByRegistrationNumberIgnoreCaseAndIdNot("WP NA-1234", 5L)).thenReturn(true);

        assertThatThrownBy(() -> service.save(f))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already registered");
    }

    @Test
    @DisplayName("registration number is stored in upper case")
    void uppercasesRegistration() {
        withOrganization();
        VehicleForm f = newForm();
        f.setRegistrationNumber("wp na-1234");
        when(vehicles.save(any(Vehicle.class))).thenAnswer(i -> i.getArgument(0));

        Vehicle saved = service.save(f);

        assertThat(saved.getRegistrationNumber()).isEqualTo("WP NA-1234");
    }

    @Test
    @DisplayName("deleting a vehicle is a soft delete")
    void deleteIsSoft() {
        Vehicle v = new Vehicle();
        v.setId(1L);
        v.setRegistrationNumber("WP NA-1234");
        when(vehicles.findById(1L)).thenReturn(Optional.of(v));

        service.delete(1L);

        assertThat(v.getStatus()).isEqualTo(RecordStatus.DELETED);
        verify(vehicles, never()).delete(any());
    }

    @Test
    @DisplayName("getting a non-existent vehicle throws NotFoundException")
    void throwsOnMissing() {
        when(vehicles.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("odometer only moves forward, never backward")
    void odometerOnlyAdvances() {
        Vehicle v = new Vehicle();
        v.setId(1L);
        v.setOdometerKm(50000);
        when(vehicles.findById(1L)).thenReturn(Optional.of(v));

        service.recordOdometer(1L, 45000);

        assertThat(v.getOdometerKm()).isEqualTo(50000);
    }

    @Test
    @DisplayName("odometer updates when the new reading is higher")
    void odometerUpdatesWhenHigher() {
        Vehicle v = new Vehicle();
        v.setId(1L);
        v.setOdometerKm(50000);
        when(vehicles.findById(1L)).thenReturn(Optional.of(v));

        service.recordOdometer(1L, 55000);

        assertThat(v.getOdometerKm()).isEqualTo(55000);
    }

    @Test
    @DisplayName("null odometer reading is a no-op")
    void nullOdometerIgnored() {
        service.recordOdometer(1L, null);
        verify(vehicles, never()).findById(any());
    }
}
