package com.fleet.service;

import com.fleet.domain.Employee;
import com.fleet.domain.Organization;
import com.fleet.domain.RecordStatus;
import com.fleet.domain.UserRole;
import com.fleet.dto.EmployeeForm;
import com.fleet.repository.EmployeeRepository;
import com.fleet.repository.OrganizationRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
import java.io.IOException;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(readOnly = true)
public class EmployeeService {

    private static final long PHOTO_MAX_BYTES = 4L * 1024 * 1024;

    private final EmployeeRepository employees;
    private final OrganizationRepository organizations;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activity;

    public EmployeeService(EmployeeRepository employees,
                           OrganizationRepository organizations,
                           PasswordEncoder passwordEncoder,
                           ActivityLogService activity) {
        this.employees = employees;
        this.organizations = organizations;
        this.passwordEncoder = passwordEncoder;
        this.activity = activity;
    }

    public Page<Employee> search(String query, Pageable pageable) {
        return employees.search(query, pageable);
    }

    public Employee get(Long id) {
        return employees.findById(id).orElseThrow(() -> new NotFoundException("Employee", id));
    }

    public List<Employee> activeDrivers() {
        return employees.findByStatusAndRoleOrderByNameAsc(RecordStatus.ACTIVE, UserRole.DRIVER);
    }

    public List<Employee> activeEmployees() {
        return employees.findByStatusOrderByNameAsc(RecordStatus.ACTIVE);
    }

    @Transactional
    public Employee save(EmployeeForm form, MultipartFile photo) {
        boolean clash = form.isNew()
                ? employees.existsByEmployeeNumberIgnoreCase(form.getEmployeeNumber())
                : employees.existsByEmployeeNumberIgnoreCaseAndIdNot(form.getEmployeeNumber(), form.getId());
        if (clash) {
            throw new BusinessRuleException("employeeNumber",
                    "Employee number " + form.getEmployeeNumber() + " is already in use");
        }
        if (form.isNew() && (form.getPassword() == null || form.getPassword().isBlank())) {
            throw new BusinessRuleException("password", "Set an initial password for the new account");
        }

        Employee employee = form.isNew() ? newEmployee() : get(form.getId());
        employee.setEmployeeNumber(form.getEmployeeNumber().trim());
        employee.setName(form.getName().trim());
        employee.setNic(form.getNic());
        employee.setGender(form.getGender());
        employee.setBirthDate(form.getBirthDate());
        employee.setJoinedDate(form.getJoinedDate());
        employee.setEmail(blankToNull(form.getEmail()));
        employee.setMobile(form.getMobile());
        employee.setTelephone(form.getTelephone());
        employee.setPermanentAddress(form.getPermanentAddress());
        employee.setTemporaryAddress(form.getTemporaryAddress());
        employee.setLicenceNumber(form.getLicenceNumber());
        employee.setLicenceExpiryDate(form.getLicenceExpiryDate());
        employee.setEpfNumber(form.getEpfNumber());
        employee.setBasicSalary(form.getBasicSalary());
        employee.setRole(form.getRole());
        employee.setDescription(form.getDescription());
        employee.setStatus(form.isActive() ? RecordStatus.ACTIVE : RecordStatus.INACTIVE);

        // A blank password field on an edit means "leave the existing password alone".
        if (form.getPassword() != null && !form.getPassword().isBlank()) {
            employee.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        }
        applyPhoto(employee, photo);

        Employee saved = employees.save(employee);
        activity.record(form.isNew() ? "CREATE" : "UPDATE", "Employee", saved.getId(),
                saved.getEmployeeNumber() + " - " + saved.getName());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Employee employee = get(id);
        if (employee.getRole() == UserRole.SUPER_ADMIN
                && employees.countByStatusAndRole(RecordStatus.ACTIVE, UserRole.SUPER_ADMIN) <= 1) {
            throw new BusinessRuleException("The last super administrator account cannot be removed");
        }
        employee.setStatus(RecordStatus.DELETED);
        activity.record("DELETE", "Employee", id, employee.getEmployeeNumber());
    }

    @Transactional
    public void resetPassword(Long id, String rawPassword) {
        Employee employee = get(id);
        employee.setPasswordHash(passwordEncoder.encode(rawPassword));
        activity.record("PASSWORD_RESET", "Employee", id, employee.getEmployeeNumber());
    }

    public byte[] photo(Long id) {
        Employee employee = get(id);
        return employee.getPhoto();
    }

    private Employee newEmployee() {
        Employee employee = new Employee();
        employee.setOrganization(defaultOrganization());
        return employee;
    }

    private Organization defaultOrganization() {
        return organizations.findAll().stream().findFirst()
                .orElseThrow(() -> new NotFoundException("No organization is configured"));
    }

    private void applyPhoto(Employee employee, MultipartFile photo) {
        if (photo == null || photo.isEmpty()) {
            return;
        }
        if (photo.getSize() > PHOTO_MAX_BYTES) {
            throw new BusinessRuleException("photo", "Photo must be 4 MB or smaller");
        }
        String contentType = photo.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessRuleException("photo", "Photo must be an image file");
        }
        try {
            employee.setPhoto(photo.getBytes());
            employee.setPhotoContentType(contentType);
        } catch (IOException e) {
            throw new BusinessRuleException("photo", "Could not read the uploaded photo");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
