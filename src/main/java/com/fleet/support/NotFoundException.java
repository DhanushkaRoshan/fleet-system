package com.fleet.support;

/** Requested record does not exist (or has been soft-deleted). Renders as HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String entity, Object id) {
        super(entity + " " + id + " was not found");
    }

    public NotFoundException(String message) {
        super(message);
    }
}
