package de.cyberparcel.apaches.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import de.cyberparcel.apaches.entity.Accessibility;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record LockerDto(
    int index,
    DimensionsDto dimensions,
    Accessibility accessibility,
    boolean isOccupied 
) {
}
    
