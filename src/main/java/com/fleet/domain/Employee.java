package com.fleet.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Setter;

/**
 * A person in the fleet: drivers, managers and administrators alike. Doubles as the
 * application's user account - {@code employeeNumber} is the login name.
 */
@Getter
@Setter
@Entity
@Table(name = "employee")
public class Employee extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @NotBlank
    @Size(max = 45)
    @Column(name = "employee_number", nullable = false, length = 45, unique = true)
    private String employeeNumber;

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String name;

    @Size(max = 24)
    @Column(length = 24)
    private String nic;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private Gender gender;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(name = "joined_date")
    private LocalDate joinedDate;

    @Email
    @Size(max = 120)
    @Column(length = 120)
    private String email;

    @Size(max = 32)
    @Column(length = 32)
    private String mobile;

    @Size(max = 32)
    @Column(length = 32)
    private String telephone;

    @Size(max = 255)
    @Column(name = "permanent_address")
    private String permanentAddress;

    @Size(max = 255)
    @Column(name = "temporary_address")
    private String temporaryAddress;

    @Size(max = 45)
    @Column(name = "licence_number", length = 45)
    private String licenceNumber;

    @Column(name = "licence_expiry_date")
    private LocalDate licenceExpiryDate;

    @Size(max = 45)
    @Column(name = "epf_number", length = 45)
    private String epfNumber;

    @Column(name = "basic_salary", precision = 12, scale = 2)
    private BigDecimal basicSalary;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private UserRole role = UserRole.DRIVER;

    /** BCrypt hash. Never holds a plaintext or MD5 value. */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    // LONGVARBINARY -> LONGBLOB. Without this Hibernate 6 maps byte[] to tinyblob,
    // which the schema validator then rejects against the LONGBLOB column.
    @Lob
    @JdbcTypeCode(SqlTypes.LONGVARBINARY)
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "photo")
    private byte[] photo;

    @Size(max = 100)
    @Column(name = "photo_content_type", length = 100)
    private String photoContentType;

    @Size(max = 500)
    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RecordStatus status = RecordStatus.ACTIVE;

    public boolean isLicenceExpiringWithin(long days) {
        return licenceExpiryDate != null
                && !licenceExpiryDate.isAfter(LocalDate.now().plusDays(days));
    }
}
