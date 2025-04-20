package com.fleet.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * A single cost event against a vehicle: a service, a repair, an accident, a fuel
 * purchase, an insurance or licence renewal, or an accessory fitted.
 */
@Getter
@Setter
@Entity
@Table(name = "maintenance")
public class Maintenance extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private MaintenanceType type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accessory_id")
    private Accessory accessory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vendor_id")
    private Vendor vendor;

    @Size(max = 64)
    @Column(name = "reference_number", length = 64)
    private String referenceNumber;

    @Size(max = 500)
    @Column(length = 500)
    private String description;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantity = BigDecimal.ONE;

    @NotNull
    @PositiveOrZero
    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal discount = BigDecimal.ZERO;

    @Column(name = "total_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalPrice = BigDecimal.ZERO;

    @Column(name = "odometer_km")
    private Integer odometerKm;

    @NotNull
    @Column(name = "performed_on", nullable = false)
    private LocalDate performedOn;

    @Column(name = "expires_on")
    private LocalDate expiresOn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RecordStatus status = RecordStatus.ACTIVE;

    /**
     * Keeps {@code totalPrice} consistent with quantity/price/discount. Called on every
     * insert and update so the column can be summed directly by report queries.
     */
    @PrePersist
    @PreUpdate
    void recalculateTotal() {
        BigDecimal qty = quantity == null ? BigDecimal.ZERO : quantity;
        BigDecimal price = unitPrice == null ? BigDecimal.ZERO : unitPrice;
        BigDecimal off = discount == null ? BigDecimal.ZERO : discount;
        BigDecimal total = qty.multiply(price).subtract(off);
        if (total.signum() < 0) {
            total = BigDecimal.ZERO;
        }
        totalPrice = total.setScale(2, RoundingMode.HALF_UP);
    }
}
