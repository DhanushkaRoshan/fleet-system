package com.fleet.service;

import com.fleet.domain.Employee;
import com.fleet.domain.Organization;
import com.fleet.dto.OrganizationForm;
import com.fleet.dto.PasswordChangeForm;
import com.fleet.repository.EmployeeRepository;
import com.fleet.repository.OrganizationRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SettingsService {

    private final OrganizationRepository organizations;
    private final EmployeeRepository employees;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activity;

    public SettingsService(OrganizationRepository organizations,
                           EmployeeRepository employees,
                           PasswordEncoder passwordEncoder,
                           ActivityLogService activity) {
        this.organizations = organizations;
        this.employees = employees;
        this.passwordEncoder = passwordEncoder;
        this.activity = activity;
    }

    public Organization organization() {
        return organizations.findAll().stream().findFirst()
                .orElseThrow(() -> new NotFoundException("No organization is configured"));
    }

    @Transactional
    public Organization saveOrganization(OrganizationForm form) {
        Organization org = organization();
        org.setCode(form.getCode().trim());
        org.setName(form.getName().trim());
        org.setAddress(form.getAddress());
        org.setEmail(form.getEmail());
        org.setTelephone(form.getTelephone());
        org.setTelephone2(form.getTelephone2());
        org.setFax(form.getFax());
        org.setWebsite(form.getWebsite());
        org.setComment(form.getComment());
        activity.record("UPDATE", "Organization", org.getId(), org.getName());
        return org;
    }

    @Transactional
    public void changePassword(String employeeNumber, PasswordChangeForm form) {
        if (!form.passwordsMatch()) {
            throw new BusinessRuleException("confirmPassword", "The two passwords do not match");
        }
        Employee employee = employees.findByEmployeeNumberIgnoreCase(employeeNumber)
                .orElseThrow(() -> new NotFoundException("Employee", employeeNumber));
        if (!passwordEncoder.matches(form.getCurrentPassword(), employee.getPasswordHash())) {
            throw new BusinessRuleException("currentPassword", "That is not your current password");
        }
        if (passwordEncoder.matches(form.getNewPassword(), employee.getPasswordHash())) {
            throw new BusinessRuleException("newPassword", "Choose a password you have not used before");
        }
        employee.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
        activity.record("PASSWORD_CHANGE", "Employee", employee.getId(), employeeNumber);
    }
}
