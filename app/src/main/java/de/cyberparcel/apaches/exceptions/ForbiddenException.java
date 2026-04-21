package de.cyberparcel.apaches.exceptions;

/**
 * Exception thrown when the client does not have permission to access a resource.
 * For example, when using a wrong secret code.
 * Maps to HTTP 403 Forbidden.
 */
public class ForbiddenException extends RuntimeException {
    
    public ForbiddenException(String message) {
        super(message);
    }
    
    public ForbiddenException(String message, Throwable cause) {
        super(message, cause);
    }
}