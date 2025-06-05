package com.fleet.support;

import com.fleet.config.FleetUserDetails;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Convenience access to the authenticated principal outside of controller arguments. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Optional<FleetUserDetails> get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof FleetUserDetails details)) {
            return Optional.empty();
        }
        return Optional.of(details);
    }

    public static String username() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? "system" : auth.getName();
    }
}
