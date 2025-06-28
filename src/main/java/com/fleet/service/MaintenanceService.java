package com.fleet.service;

import com.fleet.domain.Maintenance;
import com.fleet.domain.MaintenanceType;
import com.fleet.domain.RecordStatus;
import com.fleet.dto.MaintenanceForm;
import com.fleet.repository.AccessoryRepository;
import com.fleet.repository.MaintenanceRepository;
import com.fleet.repository.VendorRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MaintenanceService {

    private final MaintenanceRepository maintenance;
    private final AccessoryRepository accessories;
    private final VendorRepository vendors;
    private final VehicleService vehicleService;
    private final ActivityLogService activity;

    public MaintenanceService(MaintenanceRepository maintenance,
                              AccessoryRepository accessories,
                              VendorRepository vendors,
                              VehicleService vehicleService,
                              ActivityLogService activity) {
        this.maintenance = maintenance;
        this.accessories = accessories;
        this.vendors = vendors;
        this.vehicleService = vehicleService;
        this.activity = activity;
    }

    public Page<Maintenance> search(String query, MaintenanceType type, LocalDate from, LocalDate to,
                                    Pageable pageable) {
        return maintenance.search(query, type, from, to, pageable);
    }

    public Maintenance get(Long id) {
        return maintenance.findById(id).orElseThrow(() -> new NotFoundException("Maintenance record", id));
    }

    public List<Maintenance> forVehicle(Long vehicleId) {
        return maintenance.findByVehicleIdAndStatusOrderByPerformedOnDesc(vehicleId, RecordStatus.ACTIVE);
    }

    @Transactional
    public Maintenance save(MaintenanceForm form) {
        if (form.getPerformedOn() != null && form.getPerformedOn().isAfter(LocalDate.now())) {
            throw new BusinessRuleException("performedOn", "The date cannot be in the future");
        }
        if (form.getType() != null && form.getType().hasExpiry() && form.getExpiresOn() == null) {
            throw new BusinessRuleException("expiresOn",
                    form.getType().getLabel() + " entries need a renewal date");
        }

        Maintenance record = form.isNew() ? new Maintenance() : get(form.getId());
        record.setVehicle(vehicleService.get(form.getVehicleId()));
        record.setType(form.getType());
        record.setAccessory(form.getAccessoryId() == null ? null
                : accessories.findById(form.getAccessoryId())
                        .orElseThrow(() -> new NotFoundException("Accessory", form.getAccessoryId())));
        record.setVendor(form.getVendorId() == null ? null
                : vendors.findById(form.getVendorId())
                        .orElseThrow(() -> new NotFoundException("Vendor", form.getVendorId())));
        record.setReferenceNumber(form.getReferenceNumber());
        record.setDescription(form.getDescription());
        record.setQuantity(form.getQuantity());
        record.setUnitPrice(form.getUnitPrice());
        record.setDiscount(form.getDiscount());
        record.setOdometerKm(form.getOdometerKm());
        record.setPerformedOn(form.getPerformedOn());
        record.setExpiresOn(form.getType() != null && form.getType().hasExpiry() ? form.getExpiresOn() : null);
        record.setStatus(RecordStatus.ACTIVE);

        Maintenance saved = maintenance.save(record);
        vehicleService.recordOdometer(saved.getVehicle().getId(), form.getOdometerKm());

        activity.record(form.isNew() ? "CREATE" : "UPDATE", "Maintenance", saved.getId(),
                saved.getType() + " on " + saved.getVehicle().getRegistrationNumber());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Maintenance record = get(id);
        record.setStatus(RecordStatus.DELETED);
        activity.record("DELETE", "Maintenance", id, record.getType().name());
    }
}
