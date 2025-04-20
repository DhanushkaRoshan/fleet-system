package com.fleet.domain;

public enum VehicleLogType {
    CHECK_OUT("Check out"),
    CHECK_IN("Check in"),
    ODOMETER("Odometer reading"),
    INCIDENT("Incident");

    private final String label;

    VehicleLogType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
