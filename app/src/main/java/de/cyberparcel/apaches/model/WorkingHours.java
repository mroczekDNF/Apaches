package de.cyberparcel.apaches.model;

public record WorkingHours(String apacheId, Weekdays weekday, String openingTime, String closingTime) {
}
