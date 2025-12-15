package com.fleet.domain;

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

    public boolean hasExpiry() {
        return this == INSURANCE || this == LICENCE;
    }
}
