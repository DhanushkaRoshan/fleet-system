package com.fleet.dto;

import com.fleet.domain.Employee;
import com.fleet.domain.Schedule;
import com.fleet.domain.ScheduleStatus;
import com.fleet.domain.Vehicle;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

@Data
public class ScheduleForm {

    private Long id;

    @NotBlank(message = "Title is required")
    @Size(max = 150)
    private String title;

    @Size(max = 150)
    private String startFrom;

    @Size(max = 150)
    private String endTo;

    @NotNull(message = "Start date and time is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime startAt;

    @NotNull(message = "End date and time is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime endAt;

    @NotNull
    private ScheduleStatus scheduleStatus = ScheduleStatus.PLANNED;

    @Size(max = 500)
    private String description;

    @Size(max = 500)
    private String comment;

    @NotEmpty(message = "Assign at least one vehicle")
    private Set<Long> vehicleIds = new LinkedHashSet<>();

    private Set<Long> driverIds = new LinkedHashSet<>();

    public boolean isNew() {
        return id == null;
    }

    public static ScheduleForm from(Schedule s) {
        ScheduleForm f = new ScheduleForm();
        f.setId(s.getId());
        f.setTitle(s.getTitle());
        f.setStartFrom(s.getStartFrom());
        f.setEndTo(s.getEndTo());
        f.setStartAt(s.getStartAt());
        f.setEndAt(s.getEndAt());
        f.setScheduleStatus(s.getScheduleStatus());
        f.setDescription(s.getDescription());
        f.setComment(s.getComment());
        f.setVehicleIds(s.getVehicles().stream().map(Vehicle::getId)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new)));
        f.setDriverIds(s.getDrivers().stream().map(Employee::getId)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new)));
        return f;
    }
}
