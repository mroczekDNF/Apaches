package de.cyberparcel.apaches.config;

/**
 * Constants related to order processing and deadlines.
 */
public final class OrderConstants {
    
    /**
     * Number of days to add to the current date for incoming order deadlines.
     */
    public static final int INCOMING_DEADLINE_SHIFT_DAYS = 7;
    
    /**
     * Number of days to add to the current date for outgoing order deadlines.
     */
    public static final int OUTGOING_DEADLINE_SHIFT_DAYS = 7;
    
    private OrderConstants() {
        // Prevent instantiation
    }
}