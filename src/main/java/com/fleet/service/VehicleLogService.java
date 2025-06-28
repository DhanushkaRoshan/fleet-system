package com.fleet.service;

import com.fleet.domain.RecordStatus;
import com.fleet.domain.VehicleLog;
import com.fleet.dto.VehicleLogForm;
import com.fleet.repository.EmployeeRepository;
import com.fleet.repository.VehicleLogRepository;
import com.fleet.support.NotFoundException;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class VehicleLogService {

    private final VehicleLogRepository logs;
    private final EmployeeRepository employees;
    private final VehicleService vehicleService;
    private final ActivityLogService activity;

    public VehicleLogService(VehicleLogRepository logs,
                             EmployeeRepository employees,
                             VehicleService vehicleService,
                             ActivityLogService activity) {
        this.logs = logs;
        this.employees = employees;
        this.vehicleService = vehicleService;
        this.activity = activity;
    }

    public Page<VehicleLog> search(String query, Pageable pageable) {
        return logs.search(query, pageable);
    }

    public VehicleLog get(Long id) {
        return logs.findById(id).orElseThrow(() -> new NotFoundException("Vehicle log", id));
    }

    public List<VehicleLog> forVehicle(Long vehicleId) {
        return logs.findForVehicle(vehicleId, RecordStatus.ACTIVE);
    }

    @Transactional
    public VehicleLog save(VehicleLogForm form) {
        VehicleLog log = form.isNew() ? new VehicleLog() : get(form.getId());
        log.setVehicle(vehicleService.get(form.getVehicleId()));
        log.setEmployee(form.getEmployeeId() == null ? null
                : employees.findById(form.getEmployeeId())
                        .orElseThrow(() -> new NotFoundException("Employee", form.getEmployeeId())));
        log.setLogType(form.getLogType());
        log.setOdometerKm(form.getOdometerKm());
        log.setLoggedAt(form.getLoggedAt());
        log.setNote(form.getNote());
        log.setStatus(RecordStatus.ACTIVE);

        VehicleLog saved = logs.save(log);
        vehicleService.recordOdometer(saved.getVehicle().getId(), form.getOdometerKm());
        activity.record(form.isNew() ? "CREATE" : "UPDATE", "VehicleLog", saved.getId(),
                saved.getLogType() + " " + saved.getVehicle().getRegistrationNumber());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        VehicleLog log = get(id);
        log.setStatus(RecordStatus.DELETED);
        activity.record("DELETE", "VehicleLog", id, null);
    }
}
