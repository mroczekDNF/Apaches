package de.cyberparcel.apaches.dto;

import java.util.List;

public record ApacheDto(
    String id, 
    String location, 
    boolean isAccessible, 
    boolean isRoundTheClock, 
    List<WorkingHoursDto> workingHours,
    List<LockerDto> lockers
) {
} 
