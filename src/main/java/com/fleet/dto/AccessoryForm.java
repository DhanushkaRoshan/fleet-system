package com.fleet.dto;

import com.fleet.domain.Accessory;
import com.fleet.domain.Vendor;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

@Data
public class AccessoryForm {

    private Long id;

    @NotBlank(message = "Name is required")
    @Size(max = 120)
    private String name;

    private Long brandId;

    private Long categoryId;

    @Size(max = 32)
    private String units;

    @NotNull(message = "Unit price is required")
    @PositiveOrZero(message = "Unit price cannot be negative")
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @NotNull
    @PositiveOrZero
    @DecimalMax(value = "100.00", message = "Discount is a percentage")
    private BigDecimal discount = BigDecimal.ZERO;

    @Size(max = 500)
    private String comment;

    private Set<Long> vendorIds = new LinkedHashSet<>();

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate effectiveFrom = LocalDate.now();

    private boolean active = true;

    public boolean isNew() {
        return id == null;
    }

    public static AccessoryForm from(Accessory a) {
        AccessoryForm f = new AccessoryForm();
        f.setId(a.getId());
        f.setName(a.getName());
        f.setBrandId(a.getBrand() == null ? null : a.getBrand().getId());
        f.setCategoryId(a.getCategory() == null ? null : a.getCategory().getId());
        f.setUnits(a.getUnits());
        f.setUnitPrice(a.getUnitPrice());
        f.setDiscount(a.getDiscount());
        f.setComment(a.getComment());
        f.setVendorIds(a.getVendors().stream().map(Vendor::getId)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new)));
        f.setActive(a.getStatus() == com.fleet.domain.RecordStatus.ACTIVE);
        return f;
    }
}
