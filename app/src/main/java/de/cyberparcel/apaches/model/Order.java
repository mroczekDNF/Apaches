package de.cyberparcel.apaches.model;

public record Order(String id, 
    OrderStatus status, 
    String pickupDeadline
) {
}
    
