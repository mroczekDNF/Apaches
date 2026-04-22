package de.cyberparcel.apaches.service;

import de.cyberparcel.apaches.dto.ApacheRegistrationRequest;
import de.cyberparcel.apaches.dto.ApacheRegistrationResponse;
import de.cyberparcel.apaches.entity.Apache;
import de.cyberparcel.apaches.exceptions.BadRequestException;
import de.cyberparcel.apaches.exceptions.ConflictException;
import de.cyberparcel.apaches.exceptions.NotFoundException;
import de.cyberparcel.apaches.repository.ApacheRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ApacheService {
    
    private static final Logger logger = LoggerFactory.getLogger(ApacheService.class);
    private final ApacheRepository apacheRepository;
    
    public ApacheService(ApacheRepository apacheRepository) {
        this.apacheRepository = apacheRepository;
    }
    
    /**
     * @param request the Apache data to register
     * @return ApacheRegistrationResponse with the generated Apache ID
     * @throws ConflictException if Apache with the same ID already exists
     */

    public ApacheRegistrationResponse registerApache(ApacheRegistrationRequest request) {
        logger.info("Registering Apache with ID: {} and location: {}", request.id(), request.location());
        
        if (apacheRepository.existsById(request.id())) {
            logger.warn("Apache with ID {} already exists", request.id());
            throw new ConflictException("Apache with ID " + request.id() + " already exists");
        }
        
        Apache apache = toEntity(request);
        
        String savedId = apacheRepository.save(apache);
        logger.info("Successfully registered Apache with ID: {}", savedId);
        
        return toResponse(savedId);
    }

    /**
     * @param id Apache ID
     * @throws NotFoundException if Apache with the given ID does not exist
     */
    public void unregisterApache(String id) {
        logger.info("Unregistering apache with ID: {}", id);
        
        if (!apacheRepository.existsById(id)) {
            logger.warn("Apache with ID {} does not exist", id);
            throw new NotFoundException("Apache with ID " + id + " does not exist");
        }

        apacheRepository.deleteById(id);
        logger.info("Successfully unregistered Apache with ID: {}", id);
    }
    
    /**
     * List all registered Apaches.
     * 
     * @return list of ApacheRegistrationResponse DTOs
     */
    public List<ApacheRegistrationResponse> listAllApaches() {
        logger.info("Retrieving all registered Apaches");
        
        List<Apache> apaches = apacheRepository.findAll();
        
        return apaches.stream()
            .map(apache -> toResponse(apache.id()))
            .collect(Collectors.toList());
    }
    
    /**
     * Convert ApacheRegistrationRequest DTO to Apache entity.
     *
     * @param request the request DTO containing Apache ID and data
     * @return Apache entity
     */
    private Apache toEntity(ApacheRegistrationRequest request) {
        return new Apache(
            request.id(),
            request.location(),
            request.accessibility(),
            request.workingHoursModel(),
            request.workingHours() != null ? request.workingHours().stream()
                .map(dto -> new de.cyberparcel.apaches.entity.WorkingHours(
                    request.id(),
                    dto.weekday(),
                    dto.openingTime(),
                    dto.closingTime()
                ))
                .collect(Collectors.toList()) : null,
            request.lockers() != null ? request.lockers().stream()
                .map(dto -> new de.cyberparcel.apaches.entity.Locker(
                    request.id(),
                    dto.index(),
                    dto.dimensions().widthMm(),
                    dto.dimensions().heightMm(),
                    dto.dimensions().depthMm(),
                    dto.accessibility(),
                    null
                ))
                .collect(Collectors.toList()) : null
        );
    }
    
    /**
     * Convert Apache entity to ApacheRegistrationResponse DTO.
     * 
     * @param apacheId the Apache ID
     * @return ApacheRegistrationResponse DTO
     */
    private ApacheRegistrationResponse toResponse(String apacheId) {
        return new ApacheRegistrationResponse(apacheId);
    }
}