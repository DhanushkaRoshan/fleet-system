package com.fleet.domain;

/** Soft-delete lifecycle shared by every business record. */
public enum RecordStatus {
    ACTIVE,
    INACTIVE,
    DELETED
}
