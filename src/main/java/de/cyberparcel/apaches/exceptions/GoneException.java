package de.cyberparcel.apaches.exceptions;

/**
 * Exception thrown when the pickup deadline has passed.
 * The package has been returned to the sender.
 * Maps to HTTP 410 Gone.
 */
public class GoneException extends RuntimeException {
    
    public GoneException(String message) {
        super(message);
    }
    
    public GoneException(String message, Throwable cause) {
        super(message, cause);
    }
}