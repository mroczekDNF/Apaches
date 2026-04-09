package de.cyberparcel.apaches.dto;

import de.cyberparcel.apaches.model.Weekday;   

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record WorkingHoursDto(
    Weekday weekday, 
    String openingTime, 
    String closingTime
) { 
}
