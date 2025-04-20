package com.fleet.domain;

/**
 * Cost events recorded against a vehicle. The legacy schema had no such column and
 * instead stored the category in {@code tbl_maintaince.COMMENT}.
 */
public enum MaintenanceType {
    SERVICE("Service"),
    REPAIR("Repair"),
    ACCIDENT("Accident"),
    INSURANCE("Insurance"),
    LICENCE("Licence"),
    FUEL("Fuel"),
    ACCESSORY("Accessory");

    private final String label;

    MaintenanceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Insurance and licence entries carry a renewal date; the rest are one-off costs. */
    public boolean hasExpiry() {
        return this == INSURANCE || this == LICENCE;
    }
}
