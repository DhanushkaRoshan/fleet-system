package com.fleet.dto;

import com.fleet.domain.Vehicle;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

@Data
public class VehicleForm {

    private Long id;

    @NotBlank(message = "Registration number is required")
    @Size(max = 45)
    private String registrationNumber;

    @Size(max = 60)
    private String make;

    @Size(max = 60)
    private String model;

    @Size(max = 60)
    private String classType;

    private Long categoryId;

    private Long fuelTypeId;

    @Size(max = 45)
    private String capacity;

    @Size(max = 45)
    private String engineNumber;

    @Size(max = 45)
    private String chassisNumber;

    @Min(value = 1900, message = "Year looks out of range")
    @Max(value = 2100, message = "Year looks out of range")
    private Short yearManufactured;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate importedOn;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate registeredOn;

    @Min(0)
    @Max(64)
    private Short numberOfWheels;

    @Size(max = 45)
    private String tyreSize;

    @PositiveOrZero
    private Integer lengthMm;

    @PositiveOrZero
    private Integer widthMm;

    @PositiveOrZero
    private Integer heightMm;

    @PositiveOrZero(message = "Purchase price cannot be negative")
    private BigDecimal purchasePrice;

    @PositiveOrZero
    @Max(value = 100, message = "Depreciation is a percentage")
    private BigDecimal depreciationPerYear;

    @Size(max = 120)
    private String insuranceCompany;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate insuranceExpiryDate;

    @Size(max = 45)
    private String licenceNumber;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate licenceExpiryDate;

    @PositiveOrZero
    private Integer odometerKm = 0;

    private boolean active = true;

    public boolean isNew() {
        return id == null;
    }

    public static VehicleForm from(Vehicle v) {
        VehicleForm f = new VehicleForm();
        f.setId(v.getId());
        f.setRegistrationNumber(v.getRegistrationNumber());
        f.setMake(v.getMake());
        f.setModel(v.getModel());
        f.setClassType(v.getClassType());
        f.setCategoryId(v.getCategory() == null ? null : v.getCategory().getId());
        f.setFuelTypeId(v.getFuelType() == null ? null : v.getFuelType().getId());
        f.setCapacity(v.getCapacity());
        f.setEngineNumber(v.getEngineNumber());
        f.setChassisNumber(v.getChassisNumber());
        f.setYearManufactured(v.getYearManufactured());
        f.setImportedOn(v.getImportedOn());
        f.setRegisteredOn(v.getRegisteredOn());
        f.setNumberOfWheels(v.getNumberOfWheels());
        f.setTyreSize(v.getTyreSize());
        f.setLengthMm(v.getLengthMm());
        f.setWidthMm(v.getWidthMm());
        f.setHeightMm(v.getHeightMm());
        f.setPurchasePrice(v.getPurchasePrice());
        f.setDepreciationPerYear(v.getDepreciationPerYear());
        f.setInsuranceCompany(v.getInsuranceCompany());
        f.setInsuranceExpiryDate(v.getInsuranceExpiryDate());
        f.setLicenceNumber(v.getLicenceNumber());
        f.setLicenceExpiryDate(v.getLicenceExpiryDate());
        f.setOdometerKm(v.getOdometerKm());
        f.setActive(v.getStatus() == com.fleet.domain.RecordStatus.ACTIVE);
        return f;
    }
}
