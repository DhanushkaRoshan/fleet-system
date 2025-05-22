package com.fleet.dto;

import com.fleet.domain.FuelType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

@Data
public class FuelTypeForm {

    private Long id;

    @NotBlank(message = "Name is required")
    @Size(max = 60)
    private String name;

    @Size(max = 255)
    private String description;

    @NotNull(message = "Unit price is required")
    @PositiveOrZero(message = "Unit price cannot be negative")
    private BigDecimal unitPrice = BigDecimal.ZERO;

    /** Date the (possibly new) price takes effect; recorded in the price history. */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate effectiveFrom = LocalDate.now();

    private boolean active = true;

    public boolean isNew() {
        return id == null;
    }

    public static FuelTypeForm from(FuelType f) {
        FuelTypeForm form = new FuelTypeForm();
        form.setId(f.getId());
        form.setName(f.getName());
        form.setDescription(f.getDescription());
        form.setUnitPrice(f.getUnitPrice());
        form.setActive(f.getStatus() == com.fleet.domain.RecordStatus.ACTIVE);
        return form;
    }
}
