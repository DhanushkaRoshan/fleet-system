package com.fleet.dto;

import com.fleet.domain.Maintenance;
import com.fleet.domain.MaintenanceType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

@Data
public class MaintenanceForm {

    private Long id;

    @NotNull(message = "Select a vehicle")
    private Long vehicleId;

    @NotNull(message = "Select a type")
    private MaintenanceType type = MaintenanceType.SERVICE;

    private Long accessoryId;

    private Long vendorId;

    @Size(max = 64)
    private String referenceNumber;

    @Size(max = 500)
    private String description;

    @NotNull
    @PositiveOrZero(message = "Quantity cannot be negative")
    private BigDecimal quantity = BigDecimal.ONE;

    @NotNull
    @PositiveOrZero(message = "Unit price cannot be negative")
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @NotNull
    @PositiveOrZero(message = "Discount cannot be negative")
    private BigDecimal discount = BigDecimal.ZERO;

    @PositiveOrZero
    private Integer odometerKm;

    @NotNull(message = "Date is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate performedOn = LocalDate.now();

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expiresOn;

    public boolean isNew() {
        return id == null;
    }

    public static MaintenanceForm from(Maintenance m) {
        MaintenanceForm f = new MaintenanceForm();
        f.setId(m.getId());
        f.setVehicleId(m.getVehicle().getId());
        f.setType(m.getType());
        f.setAccessoryId(m.getAccessory() == null ? null : m.getAccessory().getId());
        f.setVendorId(m.getVendor() == null ? null : m.getVendor().getId());
        f.setReferenceNumber(m.getReferenceNumber());
        f.setDescription(m.getDescription());
        f.setQuantity(m.getQuantity());
        f.setUnitPrice(m.getUnitPrice());
        f.setDiscount(m.getDiscount());
        f.setOdometerKm(m.getOdometerKm());
        f.setPerformedOn(m.getPerformedOn());
        f.setExpiresOn(m.getExpiresOn());
        return f;
    }
}
