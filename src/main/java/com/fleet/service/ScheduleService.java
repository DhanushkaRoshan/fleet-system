package com.fleet.service;

import com.fleet.domain.RecordStatus;
import com.fleet.domain.Schedule;
import com.fleet.domain.ScheduleStatus;
import com.fleet.dto.ScheduleForm;
import com.fleet.repository.EmployeeRepository;
import com.fleet.repository.ScheduleRepository;
import com.fleet.repository.VehicleRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ScheduleService {

    private final ScheduleRepository schedules;
    private final VehicleRepository vehicles;
    private final EmployeeRepository employees;
    private final ActivityLogService activity;

    public ScheduleService(ScheduleRepository schedules,
                           VehicleRepository vehicles,
                           EmployeeRepository employees,
                           ActivityLogService activity) {
        this.schedules = schedules;
        this.vehicles = vehicles;
        this.employees = employees;
        this.activity = activity;
    }

    public Page<Schedule> search(String query, ScheduleStatus status, Pageable pageable) {
        Page<Schedule> page = schedules.search(query, status, pageable);
        if (!page.isEmpty()) {
            // Populate each row's vehicles and drivers before the transaction closes.
            schedules.fetchAssignments(page.getContent().stream().map(Schedule::getId).toList());
        }
        return page;
    }

    public Schedule get(Long id) {
        return schedules.findByIdWithAssignments(id).orElseThrow(() -> new NotFoundException("Schedule", id));
    }

    public List<Schedule> upcomingForDriver(Long driverId) {
        return schedules.findUpcomingForDriver(driverId, LocalDateTime.now());
    }

    public List<Schedule> between(LocalDateTime from, LocalDateTime to) {
        return schedules.findBetween(from, to);
    }

    @Transactional
    public Schedule save(ScheduleForm form) {
        if (form.getStartAt() != null && form.getEndAt() != null && !form.getEndAt().isAfter(form.getStartAt())) {
            throw new BusinessRuleException("endAt", "The end time must be after the start time");
        }

        List<Long> vehicleIds = List.copyOf(form.getVehicleIds());
        List<Schedule> conflicts = schedules.findConflicts(
                vehicleIds, form.getStartAt(), form.getEndAt(), form.getId());
        if (!conflicts.isEmpty()) {
            String clashing = conflicts.stream().map(Schedule::getTitle).distinct().collect(Collectors.joining(", "));
            throw new BusinessRuleException("vehicleIds",
                    "A selected vehicle is already booked for this window by: " + clashing);
        }

        Schedule schedule = form.isNew() ? new Schedule() : get(form.getId());
        schedule.setTitle(form.getTitle().trim());
        schedule.setStartFrom(form.getStartFrom());
        schedule.setEndTo(form.getEndTo());
        schedule.setStartAt(form.getStartAt());
        schedule.setEndAt(form.getEndAt());
        schedule.setScheduleStatus(form.getScheduleStatus());
        schedule.setDescription(form.getDescription());
        schedule.setComment(form.getComment());
        schedule.setStatus(RecordStatus.ACTIVE);
        schedule.setVehicles(new LinkedHashSet<>(vehicles.findAllById(vehicleIds)));
        schedule.setDrivers(form.getDriverIds() == null || form.getDriverIds().isEmpty()
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(employees.findAllById(form.getDriverIds())));

        Schedule saved = schedules.save(schedule);
        activity.record(form.isNew() ? "CREATE" : "UPDATE", "Schedule", saved.getId(), saved.getTitle());
        return saved;
    }

    @Transactional
    public void updateStatus(Long id, ScheduleStatus status) {
        Schedule schedule = get(id);
        schedule.setScheduleStatus(status);
        activity.record("STATUS", "Schedule", id, status.name());
    }

    @Transactional
    public void delete(Long id) {
        Schedule schedule = get(id);
        schedule.setStatus(RecordStatus.DELETED);
        activity.record("DELETE", "Schedule", id, schedule.getTitle());
    }
}
