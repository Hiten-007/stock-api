package org.stockmarket.stockapi.exception;

/**
 * Thrown when a requested resource cannot be found (maps to HTTP 404).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
