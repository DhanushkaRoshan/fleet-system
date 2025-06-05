package com.fleet.support;

/**
 * A rule the user can fix by changing their input - a duplicate registration number, a
 * double-booked vehicle. Surfaced as a field error or a flash message, not a stack trace.
 */
public class BusinessRuleException extends RuntimeException {

    private final String field;

    public BusinessRuleException(String message) {
        this(null, message);
    }

    public BusinessRuleException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }

    public boolean hasField() {
        return field != null;
    }
}
