package org.stockmarket.stockapi.exception;

/**
 * Thrown for invalid client input (maps to HTTP 400).
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
