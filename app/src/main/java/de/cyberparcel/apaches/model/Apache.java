package de.cyberparcel.apaches.model;

public record Apache(
    String id, 
    String location, 
    boolean isAccessible, 
    boolean isRoundTheClock
) {
}