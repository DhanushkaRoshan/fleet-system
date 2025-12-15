package com.fleet.domain;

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
