package com.chinmayi.inventory.exception;

/**
 * Thrown during billing when requested quantity exceeds available stock -> HTTP 409.
 */
public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String message) {
        super(message);
    }
}
