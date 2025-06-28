package com.fleet.service;

import com.fleet.domain.Employee;
import com.fleet.domain.PasswordResetToken;
import com.fleet.domain.RecordStatus;
import com.fleet.repository.EmployeeRepository;
import com.fleet.repository.PasswordResetTokenRepository;
import com.fleet.support.BusinessRuleException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Emails a single-use reset link. Replaces the legacy flow, which generated a new
 * password server-side and mailed the plaintext.
 */
@Service
public class PasswordResetService {

    private static final Duration TOKEN_TTL = Duration.ofHours(2);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final EmployeeRepository employees;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;

    public PasswordResetService(EmployeeRepository employees,
                                PasswordResetTokenRepository tokens,
                                PasswordEncoder passwordEncoder,
                                MailService mailService) {
        this.employees = employees;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
    }

    /**
     * Always succeeds from the caller's point of view - an unknown identifier must not
     * reveal whether an account exists.
     */
    @Transactional
    public void requestReset(String identifier, String baseUrl) {
        tokens.deleteExpired(Instant.now());
        Optional<Employee> match = employees
                .findByEmployeeNumberIgnoreCaseAndStatus(identifier, RecordStatus.ACTIVE)
                .or(() -> employees.findByEmailIgnoreCaseAndStatus(identifier, RecordStatus.ACTIVE));
        if (match.isEmpty()) {
            return;
        }
        Employee employee = match.get();
        if (employee.getEmail() == null || employee.getEmail().isBlank()) {
            return;
        }

        byte[] raw = new byte[32];
        RANDOM.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);

        PasswordResetToken entity = new PasswordResetToken();
        entity.setTokenHash(sha256(token));
        entity.setEmployee(employee);
        entity.setExpiresAt(Instant.now().plus(TOKEN_TTL));
        tokens.save(entity);

        mailService.send(employee.getEmail(), "Reset your Fleet Management password", """
                Hello %s,

                A password reset was requested for your account (%s).
                Open the link below within %d hours to choose a new password:

                %s/reset-password?token=%s

                If you did not ask for this, you can ignore this message - your current
                password stays valid.
                """.formatted(employee.getName(), employee.getEmployeeNumber(),
                TOKEN_TTL.toHours(), baseUrl, token));
    }

    @Transactional(readOnly = true)
    public boolean isTokenValid(String token) {
        return token != null && tokens.findByTokenHash(sha256(token))
                .filter(PasswordResetToken::isUsable)
                .isPresent();
    }

    @Transactional
    public void completeReset(String token, String newPassword) {
        PasswordResetToken entity = tokens.findByTokenHash(sha256(token))
                .filter(PasswordResetToken::isUsable)
                .orElseThrow(() -> new BusinessRuleException("token",
                        "That reset link has expired or has already been used"));
        Employee employee = entity.getEmployee();
        employee.setPasswordHash(passwordEncoder.encode(newPassword));
        entity.setUsedAt(Instant.now());
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required but unavailable", e);
        }
    }
}
