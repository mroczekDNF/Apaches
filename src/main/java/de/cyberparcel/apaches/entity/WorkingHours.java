package de.cyberparcel.apaches.entity;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record WorkingHours(
    String apacheId,
    DayOfWeek weekday,
    LocalTime openingTime, 
    LocalTime closingTime
) {
}
