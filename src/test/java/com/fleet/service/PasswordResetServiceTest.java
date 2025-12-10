package com.fleet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleet.domain.Employee;
import com.fleet.domain.PasswordResetToken;
import com.fleet.domain.RecordStatus;
import com.fleet.repository.EmployeeRepository;
import com.fleet.repository.PasswordResetTokenRepository;
import com.fleet.support.BusinessRuleException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
class PasswordResetServiceTest {

    @Mock EmployeeRepository employees;
    @Mock PasswordResetTokenRepository tokens;
    @Mock PasswordEncoder passwordEncoder;
    @Mock MailService mailService;

    @InjectMocks PasswordResetService service;

    private Employee activeEmployee() {
        Employee e = new Employee();
        e.setId(1L);
        e.setEmployeeNumber("EMP001");
        e.setName("Roshan");
        e.setEmail("admin@greyhound.example");
        e.setStatus(RecordStatus.ACTIVE);
        return e;
    }

    @Test
    @DisplayName("requesting reset for an unknown identifier does not send an email")
    void unknownIdentifierSilent() {
        when(employees.findByEmployeeNumberIgnoreCaseAndStatus("UNKNOWN", RecordStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(employees.findByEmailIgnoreCaseAndStatus("UNKNOWN", RecordStatus.ACTIVE))
                .thenReturn(Optional.empty());

        service.requestReset("UNKNOWN", "http://localhost:8080");

        verify(mailService, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("requesting reset for an employee without email does not send")
    void noEmailSilent() {
        Employee e = activeEmployee();
        e.setEmail(null);
        when(employees.findByEmployeeNumberIgnoreCaseAndStatus("EMP001", RecordStatus.ACTIVE))
                .thenReturn(Optional.of(e));

        service.requestReset("EMP001", "http://localhost:8080");

        verify(mailService, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("requesting reset for a valid employee sends an email and creates a token")
    void validResetSendsEmail() {
        Employee e = activeEmployee();
        when(employees.findByEmployeeNumberIgnoreCaseAndStatus("EMP001", RecordStatus.ACTIVE))
                .thenReturn(Optional.of(e));

        service.requestReset("EMP001", "http://localhost:8080");

        verify(tokens).save(any(PasswordResetToken.class));
        verify(mailService).send(eq("admin@greyhound.example"), anyString(), contains("reset"));
    }

    @Test
    @DisplayName("a valid, unused, non-expired token is accepted")
    void validTokenAccepted() {
        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS));
        token.setUsedAt(null);
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(token));

        assertThat(service.isTokenValid("some-token")).isTrue();
    }

    @Test
    @DisplayName("an expired token is rejected")
    void expiredTokenRejected() {
        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(Instant.now().minus(1, ChronoUnit.HOURS));
        token.setUsedAt(null);
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(token));

        assertThat(service.isTokenValid("some-token")).isFalse();
    }

    @Test
    @DisplayName("an already-used token is rejected")
    void usedTokenRejected() {
        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS));
        token.setUsedAt(Instant.now().minus(30, ChronoUnit.MINUTES));
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(token));

        assertThat(service.isTokenValid("some-token")).isFalse();
    }

    @Test
    @DisplayName("a null token is rejected")
    void nullTokenRejected() {
        assertThat(service.isTokenValid(null)).isFalse();
    }

    @Test
    @DisplayName("completing a reset changes the password and marks the token used")
    void completeResetChangesPassword() {
        Employee e = activeEmployee();
        PasswordResetToken token = new PasswordResetToken();
        token.setEmployee(e);
        token.setExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS));
        token.setUsedAt(null);
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(token));
        when(passwordEncoder.encode("newPassword123")).thenReturn("$2a$10$newHash");

        service.completeReset("some-token", "newPassword123");

        assertThat(e.getPasswordHash()).isEqualTo("$2a$10$newHash");
        assertThat(token.getUsedAt()).isNotNull();
    }

    @Test
    @DisplayName("completing a reset with an expired token throws BusinessRuleException")
    void completeResetWithExpiredTokenThrows() {
        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(Instant.now().minus(1, ChronoUnit.HOURS));
        token.setUsedAt(null);
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.completeReset("some-token", "newPassword123"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("expired");
    }
}
