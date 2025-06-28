package com.fleet.service;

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
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class VehicleService {

    private final VehicleRepository vehicles;
    private final CategoryRepository categories;
    private final FuelTypeRepository fuelTypes;
    private final OrganizationRepository organizations;
    private final ActivityLogService activity;

    public VehicleService(VehicleRepository vehicles,
                          CategoryRepository categories,
                          FuelTypeRepository fuelTypes,
                          OrganizationRepository organizations,
                          ActivityLogService activity) {
        this.vehicles = vehicles;
        this.categories = categories;
        this.fuelTypes = fuelTypes;
        this.organizations = organizations;
        this.activity = activity;
    }

    public Page<Vehicle> search(String query, Pageable pageable) {
        return vehicles.search(query, pageable);
    }

    public Vehicle get(Long id) {
        return vehicles.findById(id).orElseThrow(() -> new NotFoundException("Vehicle", id));
    }

    /** Same vehicle as {@link #get}, with the associations the detail page renders. */
    public Vehicle getForDetail(Long id) {
        return vehicles.findDetailById(id).orElseThrow(() -> new NotFoundException("Vehicle", id));
    }

    public List<Vehicle> activeVehicles() {
        return vehicles.findByStatusOrderByRegistrationNumberAsc(RecordStatus.ACTIVE);
    }

    public BigDecimal fleetPurchaseValue() {
        return vehicles.totalFleetPurchaseValue();
    }

    @Transactional
    public Vehicle save(VehicleForm form) {
        boolean clash = form.isNew()
                ? vehicles.existsByRegistrationNumberIgnoreCase(form.getRegistrationNumber())
                : vehicles.existsByRegistrationNumberIgnoreCaseAndIdNot(form.getRegistrationNumber(), form.getId());
        if (clash) {
            throw new BusinessRuleException("registrationNumber",
                    "Vehicle " + form.getRegistrationNumber() + " is already registered");
        }

        Vehicle vehicle = form.isNew() ? newVehicle() : get(form.getId());
        vehicle.setRegistrationNumber(form.getRegistrationNumber().trim().toUpperCase());
        vehicle.setMake(form.getMake());
        vehicle.setModel(form.getModel());
        vehicle.setClassType(form.getClassType());
        vehicle.setCategory(form.getCategoryId() == null ? null
                : categories.findById(form.getCategoryId())
                        .orElseThrow(() -> new NotFoundException("Category", form.getCategoryId())));
        vehicle.setFuelType(form.getFuelTypeId() == null ? null
                : fuelTypes.findById(form.getFuelTypeId())
                        .orElseThrow(() -> new NotFoundException("Fuel type", form.getFuelTypeId())));
        vehicle.setCapacity(form.getCapacity());
        vehicle.setEngineNumber(form.getEngineNumber());
        vehicle.setChassisNumber(form.getChassisNumber());
        vehicle.setYearManufactured(form.getYearManufactured());
        vehicle.setImportedOn(form.getImportedOn());
        vehicle.setRegisteredOn(form.getRegisteredOn());
        vehicle.setNumberOfWheels(form.getNumberOfWheels());
        vehicle.setTyreSize(form.getTyreSize());
        vehicle.setLengthMm(form.getLengthMm());
        vehicle.setWidthMm(form.getWidthMm());
        vehicle.setHeightMm(form.getHeightMm());
        vehicle.setPurchasePrice(form.getPurchasePrice());
        vehicle.setDepreciationPerYear(form.getDepreciationPerYear());
        vehicle.setInsuranceCompany(form.getInsuranceCompany());
        vehicle.setInsuranceExpiryDate(form.getInsuranceExpiryDate());
        vehicle.setLicenceNumber(form.getLicenceNumber());
        vehicle.setLicenceExpiryDate(form.getLicenceExpiryDate());
        vehicle.setOdometerKm(form.getOdometerKm() == null ? 0 : form.getOdometerKm());
        vehicle.setStatus(form.isActive() ? RecordStatus.ACTIVE : RecordStatus.INACTIVE);

        Vehicle saved = vehicles.save(vehicle);
        activity.record(form.isNew() ? "CREATE" : "UPDATE", "Vehicle", saved.getId(), saved.getRegistrationNumber());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Vehicle vehicle = get(id);
        vehicle.setStatus(RecordStatus.DELETED);
        activity.record("DELETE", "Vehicle", id, vehicle.getRegistrationNumber());
    }

    /** Moves the odometer forward only; a lower reading is a data-entry slip, not a rollback. */
    @Transactional
    public void recordOdometer(Long vehicleId, Integer reading) {
        if (reading == null) {
            return;
        }
        Vehicle vehicle = get(vehicleId);
        if (vehicle.getOdometerKm() == null || reading > vehicle.getOdometerKm()) {
            vehicle.setOdometerKm(reading);
        }
    }

    private Vehicle newVehicle() {
        Vehicle vehicle = new Vehicle();
        vehicle.setOrganization(defaultOrganization());
        return vehicle;
    }

    private Organization defaultOrganization() {
        return organizations.findAll().stream().findFirst()
                .orElseThrow(() -> new NotFoundException("No organization is configured"));
    }
}
