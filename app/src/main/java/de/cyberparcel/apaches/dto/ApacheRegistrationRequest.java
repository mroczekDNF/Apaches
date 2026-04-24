package de.cyberparcel.apaches.dto;

import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import de.cyberparcel.apaches.entity.Accessibility;
import de.cyberparcel.apaches.entity.WorkingHoursModel;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record ApacheRegistrationRequest(
    String apacheId,
    String location,
    Accessibility accessibility,
    WorkingHoursModel workingHoursModel,
    List<WorkingHoursDto> workingHours,
    List<LockerRegistrationRequest> lockers
) {}
