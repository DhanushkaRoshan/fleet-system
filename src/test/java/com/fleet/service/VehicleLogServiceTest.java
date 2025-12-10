package com.fleet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleet.domain.Employee;
import com.fleet.domain.RecordStatus;
import com.fleet.domain.Vehicle;
import com.fleet.domain.VehicleLog;
import com.fleet.domain.VehicleLogType;
import com.fleet.dto.VehicleLogForm;
import com.fleet.repository.EmployeeRepository;
import com.fleet.repository.VehicleLogRepository;
import com.fleet.support.NotFoundException;
import java.time.LocalDateTime;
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
class VehicleLogServiceTest {

    @Mock VehicleLogRepository logs;
    @Mock EmployeeRepository employees;
    @Mock VehicleService vehicleService;
    @Mock ActivityLogService activity;

    @InjectMocks VehicleLogService service;

    private VehicleLogForm newForm() {
        VehicleLogForm f = new VehicleLogForm();
        f.setVehicleId(1L);
        f.setLogType(VehicleLogType.CHECK_OUT);
        f.setLoggedAt(LocalDateTime.now());
        f.setOdometerKm(50000);
        return f;
    }

    private void withVehicle() {
        Vehicle v = new Vehicle();
        v.setId(1L);
        v.setRegistrationNumber("WP NA-1234");
        when(vehicleService.get(1L)).thenReturn(v);
    }

    @Test
    @DisplayName("saving a log entry assigns the vehicle and records it")
    void savesWithVehicle() {
        withVehicle();
        when(logs.save(any(VehicleLog.class))).thenAnswer(i -> i.getArgument(0));

        VehicleLog saved = service.save(newForm());

        assertThat(saved.getVehicle().getRegistrationNumber()).isEqualTo("WP NA-1234");
        assertThat(saved.getLogType()).isEqualTo(VehicleLogType.CHECK_OUT);
        assertThat(saved.getStatus()).isEqualTo(RecordStatus.ACTIVE);
    }

    @Test
    @DisplayName("saving a log entry with an employee resolves the employee")
    void resolvesEmployee() {
        withVehicle();
        Employee emp = new Employee();
        emp.setId(4L);
        emp.setName("Sunil");
        when(employees.findById(4L)).thenReturn(Optional.of(emp));
        when(logs.save(any(VehicleLog.class))).thenAnswer(i -> i.getArgument(0));

        VehicleLogForm f = newForm();
        f.setEmployeeId(4L);

        VehicleLog saved = service.save(f);

        assertThat(saved.getEmployee().getName()).isEqualTo("Sunil");
    }

    @Test
    @DisplayName("saving a log with a missing employee throws NotFoundException")
    void throwsOnMissingEmployee() {
        withVehicle();
        when(employees.findById(99L)).thenReturn(Optional.empty());

        VehicleLogForm f = newForm();
        f.setEmployeeId(99L);

        assertThatThrownBy(() -> service.save(f))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("saving a log entry updates the vehicle odometer")
    void updatesOdometer() {
        withVehicle();
        when(logs.save(any(VehicleLog.class))).thenAnswer(i -> i.getArgument(0));

        VehicleLogForm f = newForm();
        f.setOdometerKm(55000);

        service.save(f);

        verify(vehicleService).recordOdometer(1L, 55000);
    }

    @Test
    @DisplayName("deleting a vehicle log is a soft delete")
    void deleteIsSoft() {
        VehicleLog log = new VehicleLog();
        log.setId(1L);
        when(logs.findById(1L)).thenReturn(Optional.of(log));

        service.delete(1L);

        assertThat(log.getStatus()).isEqualTo(RecordStatus.DELETED);
        verify(logs, never()).delete(any());
    }

    @Test
    @DisplayName("getting a non-existent log throws NotFoundException")
    void throwsOnMissing() {
        when(logs.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(NotFoundException.class);
    }
}
