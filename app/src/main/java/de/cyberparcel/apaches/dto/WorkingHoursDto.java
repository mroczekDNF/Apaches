package de.cyberparcel.apaches.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record WorkingHoursDto(
    DayOfWeek weekday, 
    LocalTime openingTime, 
    LocalTime closingTime
) { 
}
