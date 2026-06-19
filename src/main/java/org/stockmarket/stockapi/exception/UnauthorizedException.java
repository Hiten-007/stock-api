package org.stockmarket.stockapi.exception;

/**
 * Thrown when an authenticated user attempts to access another user's resource (HTTP 403).
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
