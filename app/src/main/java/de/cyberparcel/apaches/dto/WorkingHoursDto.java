package de.cyberparcel.apaches.dto;

import java.time.LocalTime;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record WorkingHoursDto(
    int dayOfWeek,
    LocalTime openTime,
    LocalTime closeTime
) { 
}
