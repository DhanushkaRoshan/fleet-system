package com.fleet.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "organization")
public class Organization extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 32)
    @Column(nullable = false, length = 32, unique = true)
    private String code;

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String name;

    @Size(max = 255)
    private String address;

    @Email
    @Size(max = 120)
    @Column(length = 120)
    private String email;

    @Size(max = 32)
    @Column(length = 32)
    private String telephone;

    @Size(max = 32)
    @Column(length = 32)
    private String telephone2;

    @Size(max = 32)
    @Column(length = 32)
    private String fax;

    @Size(max = 120)
    @Column(length = 120)
    private String website;

    @Size(max = 500)
    @Column(length = 500)
    private String comment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RecordStatus status = RecordStatus.ACTIVE;
}
