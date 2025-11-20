package com.fleet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleet.domain.Employee;
import com.fleet.domain.Organization;
import com.fleet.domain.RecordStatus;
import com.fleet.domain.UserRole;
import com.fleet.dto.EmployeeForm;
import com.fleet.repository.EmployeeRepository;
import com.fleet.repository.OrganizationRepository;
import com.fleet.support.BusinessRuleException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmployeeServiceTest {

    @Mock EmployeeRepository employees;
    @Mock OrganizationRepository organizations;
    @Mock PasswordEncoder passwordEncoder;
    @Mock ActivityLogService activity;

    @InjectMocks EmployeeService service;

    private static EmployeeForm newForm() {
        EmployeeForm f = new EmployeeForm();
        f.setEmployeeNumber("EMP100");
        f.setName("Nimal Perera");
        f.setRole(UserRole.DRIVER);
        f.setPassword("secret12345");
        f.setActive(true);
        return f;
    }

    private void withOrganization() {
        Organization org = new Organization();
        org.setId(1L);
        when(organizations.findAll()).thenReturn(List.of(org));
    }

    @Test
    @DisplayName("a duplicate employee number is refused before anything is written")
    void rejectsDuplicateNumber() {
        when(employees.existsByEmployeeNumberIgnoreCase("EMP100")).thenReturn(true);

        assertThatThrownBy(() -> service.save(newForm(), null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already in use");

        verify(employees, never()).save(any());
    }

    @Test
    @DisplayName("a new account without a password is refused")
    void requiresPasswordOnCreate() {
        EmployeeForm f = newForm();
        f.setPassword("   ");

        assertThatThrownBy(() -> service.save(f, null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("initial password");
    }

    @Test
    @DisplayName("the password is stored as a hash, never as typed")
    void hashesPassword() {
        withOrganization();
        when(passwordEncoder.encode("secret12345")).thenReturn("$2a$10$hashed");
        when(employees.save(any(Employee.class))).thenAnswer(i -> i.getArgument(0));

        Employee saved = service.save(newForm(), null);

        assertThat(saved.getPasswordHash()).isEqualTo("$2a$10$hashed");
        assertThat(saved.getPasswordHash()).isNotEqualTo("secret12345");
    }

    @Test
    @DisplayName("a blank password on an edit leaves the existing hash alone")
    void blankPasswordKeepsCurrentOne() {
        Employee existing = new Employee();
        existing.setId(5L);
        existing.setPasswordHash("$2a$10$original");
        when(employees.findById(5L)).thenReturn(Optional.of(existing));
        when(employees.save(any(Employee.class))).thenAnswer(i -> i.getArgument(0));

        EmployeeForm f = newForm();
        f.setId(5L);
        f.setPassword("");

        Employee saved = service.save(f, null);

        assertThat(saved.getPasswordHash()).isEqualTo("$2a$10$original");
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    @DisplayName("the last super administrator cannot be deleted")
    void protectsLastSuperAdmin() {
        Employee admin = new Employee();
        admin.setId(1L);
        admin.setRole(UserRole.SUPER_ADMIN);
        admin.setEmployeeNumber("EMP001");
        when(employees.findById(1L)).thenReturn(Optional.of(admin));
        when(employees.countByStatusAndRole(RecordStatus.ACTIVE, UserRole.SUPER_ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("last super administrator");

        assertThat(admin.getStatus()).isEqualTo(RecordStatus.ACTIVE);
    }

    @Test
    @DisplayName("deleting is a soft delete, not a row removal")
    void deleteIsSoft() {
        Employee driver = new Employee();
        driver.setId(4L);
        driver.setRole(UserRole.DRIVER);
        driver.setEmployeeNumber("EMP004");
        when(employees.findById(4L)).thenReturn(Optional.of(driver));

        service.delete(4L);

        assertThat(driver.getStatus()).isEqualTo(RecordStatus.DELETED);
        verify(employees, never()).delete(any());
    }
}
