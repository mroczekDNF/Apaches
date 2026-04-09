package de.cyberparcel.apaches.model;

public record WorkingHours(
    String apacheId, 
    Weekday weekday, 
    String openingTime, 
    String closingTime
) {
}
