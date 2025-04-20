package com.fleet.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "vehicle")
public class Vehicle extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @NotBlank
    @Size(max = 45)
    @Column(name = "registration_number", nullable = false, length = 45, unique = true)
    private String registrationNumber;

    @Size(max = 60)
    @Column(length = 60)
    private String make;

    @Size(max = 60)
    @Column(length = 60)
    private String model;

    @Size(max = 60)
    @Column(name = "class_type", length = 60)
    private String classType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fuel_type_id")
    private FuelType fuelType;

    @Size(max = 45)
    @Column(length = 45)
    private String capacity;

    @Size(max = 45)
    @Column(name = "engine_number", length = 45)
    private String engineNumber;

    @Size(max = 45)
    @Column(name = "chassis_number", length = 45)
    private String chassisNumber;

    @Column(name = "year_manufactured")
    private Short yearManufactured;

    @Column(name = "imported_on")
    private LocalDate importedOn;

    @Column(name = "registered_on")
    private LocalDate registeredOn;

    @Column(name = "number_of_wheels")
    private Short numberOfWheels;

    @Size(max = 45)
    @Column(name = "tyre_size", length = 45)
    private String tyreSize;

    @Column(name = "length_mm")
    private Integer lengthMm;

    @Column(name = "width_mm")
    private Integer widthMm;

    @Column(name = "height_mm")
    private Integer heightMm;

    @PositiveOrZero
    @Column(name = "purchase_price", precision = 14, scale = 2)
    private BigDecimal purchasePrice;

    @PositiveOrZero
    @Column(name = "depreciation_per_year", precision = 6, scale = 2)
    private BigDecimal depreciationPerYear;

    @Size(max = 120)
    @Column(name = "insurance_company", length = 120)
    private String insuranceCompany;

    @Column(name = "insurance_expiry_date")
    private LocalDate insuranceExpiryDate;

    @Size(max = 45)
    @Column(name = "licence_number", length = 45)
    private String licenceNumber;

    @Column(name = "licence_expiry_date")
    private LocalDate licenceExpiryDate;

    @PositiveOrZero
    @Column(name = "odometer_km", nullable = false)
    private Integer odometerKm = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RecordStatus status = RecordStatus.ACTIVE;

    /** Straight-line book value from the purchase price and registration date. */
    public BigDecimal currentBookValue() {
        if (purchasePrice == null) {
            return null;
        }
        if (depreciationPerYear == null || registeredOn == null) {
            return purchasePrice;
        }
        long years = java.time.temporal.ChronoUnit.YEARS.between(registeredOn, LocalDate.now());
        BigDecimal lost = purchasePrice
                .multiply(depreciationPerYear)
                .multiply(BigDecimal.valueOf(Math.max(years, 0)))
                .movePointLeft(2);
        BigDecimal value = purchasePrice.subtract(lost);
        return value.signum() < 0 ? BigDecimal.ZERO : value;
    }

    public String displayName() {
        StringBuilder sb = new StringBuilder(registrationNumber);
        if (make != null || model != null) {
            sb.append(" (").append(make == null ? "" : make);
            if (model != null) {
                sb.append(make == null ? "" : " ").append(model);
            }
            sb.append(')');
        }
        return sb.toString();
    }
}
