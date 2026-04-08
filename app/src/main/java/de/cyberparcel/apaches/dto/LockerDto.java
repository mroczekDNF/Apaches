package de.cyberparcel.apaches.dto;

public record LockerDto(
    int index,
    DimensionsDto dimensions,
    boolean isAccessible,
    boolean isOccupied 
) {
}
    
