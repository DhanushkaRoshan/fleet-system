package com.fleet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.fleet.domain.Employee;
import com.fleet.dto.PasswordChangeForm;
import com.fleet.repository.EmployeeRepository;
import com.fleet.repository.OrganizationRepository;
import com.fleet.support.BusinessRuleException;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SettingsServiceTest {

    @Mock OrganizationRepository organizations;
    @Mock EmployeeRepository employees;
    @Mock ActivityLogService activity;

    // A real encoder here: the point of these tests is the hashing behaviour.
    PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @InjectMocks SettingsService service;

    SettingsServiceTest() {
    }

    private SettingsService service() {
        return new SettingsService(organizations, employees, passwordEncoder, activity);
    }

    private Employee employeeWith(String currentPassword) {
        Employee e = new Employee();
        e.setId(1L);
        e.setEmployeeNumber("EMP001");
        e.setPasswordHash(passwordEncoder.encode(currentPassword));
        when(employees.findByEmployeeNumberIgnoreCase("EMP001")).thenReturn(Optional.of(e));
        return e;
    }

    private static PasswordChangeForm form(String current, String next, String confirm) {
        PasswordChangeForm f = new PasswordChangeForm();
        f.setCurrentPassword(current);
        f.setNewPassword(next);
        f.setConfirmPassword(confirm);
        return f;
    }

    @Test
    @DisplayName("the new password replaces the old hash")
    void changesPassword() {
        Employee e = employeeWith("oldpass12345");
        String before = e.getPasswordHash();

        service().changePassword("EMP001", form("oldpass12345", "newpass12345", "newpass12345"));

        assertThat(e.getPasswordHash()).isNotEqualTo(before);
        assertThat(passwordEncoder.matches("newpass12345", e.getPasswordHash())).isTrue();
    }

    @Test
    @DisplayName("the current password must be right")
    void rejectsWrongCurrentPassword() {
        employeeWith("oldpass12345");

        assertThatThrownBy(() ->
                service().changePassword("EMP001", form("wrong", "newpass12345", "newpass12345")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("current password");
    }

    @Test
    @DisplayName("the confirmation must match")
    void rejectsMismatchedConfirmation() {
        employeeWith("oldpass12345");

        assertThatThrownBy(() ->
                service().changePassword("EMP001", form("oldpass12345", "newpass12345", "different12345")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("do not match");
    }

    @Test
    @DisplayName("reusing the current password is refused")
    void rejectsReuse() {
        employeeWith("samepass12345");

        assertThatThrownBy(() ->
                service().changePassword("EMP001", form("samepass12345", "samepass12345", "samepass12345")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("not used before");
    }
}
