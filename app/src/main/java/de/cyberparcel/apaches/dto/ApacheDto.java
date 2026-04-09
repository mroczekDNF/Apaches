package de.cyberparcel.apaches.dto;

import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record ApacheDto(
    String id, 
    String location, 
    boolean isAccessible, 
    boolean isRoundTheClock, 
    List<WorkingHoursDto> workingHours,
    List<LockerDto> lockers
) {
} 
