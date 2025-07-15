package com.fleet.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Application settings bound from the {@code fleet.*} keys in application.yml. */
@ConfigurationProperties(prefix = "fleet")
public record FleetProperties(Mail mail, Maps maps) {

    public record Mail(String from, boolean enabled) {
    }

    public record Maps(String googleApiKey) {
        public boolean hasGoogleKey() {
            return googleApiKey != null && !googleApiKey.isBlank();
        }
    }
}
