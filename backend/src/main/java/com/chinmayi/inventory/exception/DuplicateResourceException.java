package com.chinmayi.inventory.exception;

/**
 * Thrown when attempting to create/update a record with an existing unique key (e.g. duplicate SKU or username) -> HTTP 409.
 */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
