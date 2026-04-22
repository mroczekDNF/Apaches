package de.cyberparcel.apaches.mapper;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import de.cyberparcel.apaches.dto.ApacheRegistrationRequest;
import de.cyberparcel.apaches.dto.ApacheResponse;
import de.cyberparcel.apaches.dto.DimensionsDto;
import de.cyberparcel.apaches.dto.LockerDto;
import de.cyberparcel.apaches.dto.WorkingHoursDto;
import de.cyberparcel.apaches.entity.Apache;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.entity.WorkingHours;

@Component
public class ApacheMapper {
    /**
     * Convert ApacheRegistrationRequest DTO to Apache entity.
     *
     * @param request the request DTO containing Apache ID and data
     * @return Apache entity
     */
    public Apache toEntity(ApacheRegistrationRequest request) {
        return new Apache(
                request.id(),
                request.location(),
                request.accessibility(),
                request.workingHoursModel(),
                request.workingHours() != null ? request.workingHours().stream()
                        .map(dto -> new WorkingHours(
                                request.id(),
                                dto.weekday(),
                                dto.openingTime(),
                                dto.closingTime()))
                        .collect(Collectors.toList()) : null,
                request.lockers() != null ? request.lockers().stream()
                        .map(dto -> new Locker(
                                request.id(),
                                dto.index(),
                                dto.dimensions().widthMm(),
                                dto.dimensions().heightMm(),
                                dto.dimensions().depthMm(),
                                dto.accessibility(),
                                null))
                        .collect(Collectors.toList()) : null);
    }

    /**
     * Map Apache entity to tiny (without lockers) ApacheResponse DTO
     * 
     * @param entityApache entity to map
     * @return ApacheResponse
     */
    public ApacheResponse toTinyApacheResponse(Apache entity) {
        return new ApacheResponse(
                entity.id(),
                entity.location(),
                entity.accessibility(),
                entity.workingHoursModel(),
                entity.workingHours() != null
                        ? entity.workingHours().stream()
                                .map((e) -> new WorkingHoursDto(
                                        e.weekday(),
                                        e.openingTime(),
                                        e.closingTime()))
                                .toList()
                        : List.of(),
                List.of());
    }

    /**
     * Map Apache entity to full (with lockers) ApacheResponse DTO
     * 
     * @param entityApache entity to map
     * @return ApacheResponse
     */
    public ApacheResponse toFullApacheResponse(Apache entity) {
        return new ApacheResponse(
                entity.id(),
                entity.location(),
                entity.accessibility(),
                entity.workingHoursModel(),
                entity.workingHours() != null
                        ? entity.workingHours().stream()
                                .map((e) -> new WorkingHoursDto(
                                        e.weekday(),
                                        e.openingTime(),
                                        e.closingTime()))
                                .toList()
                        : List.of(),
                entity.lockers() != null ? entity.lockers().stream().map(
                        (e) -> new LockerDto(e.index(), new DimensionsDto(
                                e.widthMm(),
                                e.heightMm(),
                                e.depthMm()), e.accessibility(), e.packageId() != null))
                        .toList() : List.of());
    }
}
