package com.fleet.dto;

import com.fleet.domain.Employee;
import com.fleet.domain.Gender;
import com.fleet.domain.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

@Data
public class EmployeeForm {

    private Long id;

    @NotBlank(message = "Employee number is required")
    @Size(max = 45)
    private String employeeNumber;

    @NotBlank(message = "Name is required")
    @Size(max = 150)
    private String name;

    @Size(max = 24)
    private String nic;

    private Gender gender;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate birthDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate joinedDate;

    @Email(message = "Enter a valid email address")
    @Size(max = 120)
    private String email;

    @Size(max = 32)
    private String mobile;

    @Size(max = 32)
    private String telephone;

    @Size(max = 255)
    private String permanentAddress;

    @Size(max = 255)
    private String temporaryAddress;

    @Size(max = 45)
    private String licenceNumber;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate licenceExpiryDate;

    @Size(max = 45)
    private String epfNumber;

    @PositiveOrZero(message = "Salary cannot be negative")
    private BigDecimal basicSalary;

    @NotNull(message = "Role is required")
    private UserRole role = UserRole.DRIVER;

    /** Only set when creating an account or deliberately resetting the password. */
    @Size(min = 8, max = 72, message = "Password must be at least 8 characters")
    private String password;

    @Size(max = 500)
    private String description;

    private boolean active = true;

    public boolean isNew() {
        return id == null;
    }

    public static EmployeeForm from(Employee employee) {
        EmployeeForm form = new EmployeeForm();
        form.setId(employee.getId());
        form.setEmployeeNumber(employee.getEmployeeNumber());
        form.setName(employee.getName());
        form.setNic(employee.getNic());
        form.setGender(employee.getGender());
        form.setBirthDate(employee.getBirthDate());
        form.setJoinedDate(employee.getJoinedDate());
        form.setEmail(employee.getEmail());
        form.setMobile(employee.getMobile());
        form.setTelephone(employee.getTelephone());
        form.setPermanentAddress(employee.getPermanentAddress());
        form.setTemporaryAddress(employee.getTemporaryAddress());
        form.setLicenceNumber(employee.getLicenceNumber());
        form.setLicenceExpiryDate(employee.getLicenceExpiryDate());
        form.setEpfNumber(employee.getEpfNumber());
        form.setBasicSalary(employee.getBasicSalary());
        form.setRole(employee.getRole());
        form.setDescription(employee.getDescription());
        form.setActive(employee.getStatus() == com.fleet.domain.RecordStatus.ACTIVE);
        return form;
    }
}
