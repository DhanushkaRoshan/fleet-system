package com.fleet.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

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
