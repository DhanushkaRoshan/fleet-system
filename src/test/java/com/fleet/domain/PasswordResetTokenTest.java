package com.fleet.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PasswordResetTokenTest {

    @Test
    @DisplayName("an unused, non-expired token is usable")
    void usableToken() {
        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS));
        token.setUsedAt(null);

        assertThat(token.isUsable()).isTrue();
    }

    @Test
    @DisplayName("an expired token is not usable")
    void expiredToken() {
        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(Instant.now().minus(1, ChronoUnit.HOURS));
        token.setUsedAt(null);

        assertThat(token.isUsable()).isFalse();
    }

    @Test
    @DisplayName("an already-used token is not usable even if not expired")
    void usedToken() {
        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS));
        token.setUsedAt(Instant.now().minus(30, ChronoUnit.MINUTES));

        assertThat(token.isUsable()).isFalse();
    }
}
