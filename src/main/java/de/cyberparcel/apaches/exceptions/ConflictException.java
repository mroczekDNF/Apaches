package de.cyberparcel.apaches.exceptions;

/**
 * Exception thrown when the request could not be completed due to a conflict.
 * For example, no lockers fit the packages, or no capacity available.
 * Maps to HTTP 409 Conflict.
 */
public class ConflictException extends RuntimeException {
    
    public ConflictException(String message) {
        super(message);
    }
    
    public ConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}