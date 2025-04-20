package com.fleet.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** Driver check-in/check-out and odometer trail for a vehicle. */
@Getter
@Setter
@Entity
@Table(name = "vehicle_log")
public class VehicleLog extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "log_type", nullable = false, length = 24)
    private VehicleLogType logType;

    @Column(name = "odometer_km")
    private Integer odometerKm;

    @NotNull
    @Column(name = "logged_at", nullable = false)
    private LocalDateTime loggedAt;

    @Size(max = 500)
    @Column(length = 500)
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RecordStatus status = RecordStatus.ACTIVE;
}
