package com.fleet.dto;

import com.fleet.domain.VehicleLog;
import com.fleet.domain.VehicleLogType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

@Data
public class VehicleLogForm {

    private Long id;

    @NotNull(message = "Select a vehicle")
    private Long vehicleId;

    private Long employeeId;

    @NotNull(message = "Select a log type")
    private VehicleLogType logType = VehicleLogType.CHECK_OUT;

    @PositiveOrZero
    private Integer odometerKm;

    @NotNull(message = "Date and time is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime loggedAt = LocalDateTime.now().withSecond(0).withNano(0);

    @Size(max = 500)
    private String note;

    public boolean isNew() {
        return id == null;
    }

    public static VehicleLogForm from(VehicleLog l) {
        VehicleLogForm f = new VehicleLogForm();
        f.setId(l.getId());
        f.setVehicleId(l.getVehicle().getId());
        f.setEmployeeId(l.getEmployee() == null ? null : l.getEmployee().getId());
        f.setLogType(l.getLogType());
        f.setOdometerKm(l.getOdometerKm());
        f.setLoggedAt(l.getLoggedAt());
        f.setNote(l.getNote());
        return f;
    }
}
