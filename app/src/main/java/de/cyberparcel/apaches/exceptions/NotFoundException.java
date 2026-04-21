package de.cyberparcel.apaches.exceptions;

/**
 * Exception thrown when the requested resource does not exist.
 * For example, Apache, Locker, or Order not found.
 * Maps to HTTP 404 Not Found.
 */
public class NotFoundException extends RuntimeException {
    
    public NotFoundException(String message) {
        super(message);
    }
    
    public NotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}