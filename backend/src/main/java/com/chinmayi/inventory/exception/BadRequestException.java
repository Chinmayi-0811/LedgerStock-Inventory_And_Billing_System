package com.chinmayi.inventory.exception;

/**
 * Thrown for invalid business inputs (e.g. invalid date range or non-positive quantity) -> HTTP 400.
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
