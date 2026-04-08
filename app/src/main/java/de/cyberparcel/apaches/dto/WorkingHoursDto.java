package de.cyberparcel.apaches.dto;

enum Weekday {
    MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY
}

public record WorkingHoursDto(
    Weekday weekday, 
    String openingTime, 
    String closingTime
) { 
}
