package com.fleet.domain;

/**
 * Application roles. Spring Security authorities are these names prefixed with
 * {@code ROLE_}; see {@code SecurityConfig} for the URL mapping.
 */
public enum UserRole {
    SUPER_ADMIN("Super administrator"),
    ADMIN("Administrator"),
    MANAGER("Fleet manager"),
    DRIVER("Driver");

    private final String label;

    UserRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String authority() {
        return "ROLE_" + name();
    }
}
