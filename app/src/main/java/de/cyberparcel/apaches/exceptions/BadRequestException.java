package de.cyberparcel.apaches.exceptions;

/**
 * Exception thrown when the request is malformed or missing required parameters.
 * Maps to HTTP 400 Bad Request.
 */
public class BadRequestException extends RuntimeException {
    
    public BadRequestException(String message) {
        super(message);
    }
    
    public BadRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}