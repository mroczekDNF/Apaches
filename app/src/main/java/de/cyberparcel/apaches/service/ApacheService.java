package de.cyberparcel.apaches.service;

import de.cyberparcel.apaches.dto.ApacheRequest;
import de.cyberparcel.apaches.dto.ApacheResponse;
import de.cyberparcel.apaches.exceptions.BadRequestException;
import de.cyberparcel.apaches.exceptions.ConflictException;
import de.cyberparcel.apaches.model.Apache;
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
     * @return ApacheResponse with the generated Apache ID
     * @throws ConflictException if Apache with the same ID already exists
     */

    public ApacheResponse registerApache(ApacheRequest request) {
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
     * List all registered Apaches.
     * 
     * @return list of ApacheResponse DTOs
     */
    public List<ApacheResponse> listAllApaches() {
        logger.info("Retrieving all registered Apaches");
        
        List<Apache> apaches = apacheRepository.findAll();
        
        return apaches.stream()
            .map(apache -> toResponse(apache.id()))
            .collect(Collectors.toList());
    }
    
    /**
     * Convert ApacheRequest DTO to Apache entity.
     *
     * @param request the request DTO containing Apache ID and data
     * @return Apache entity
     */
    private Apache toEntity(ApacheRequest request) {
        return new Apache(
            request.id(),
            request.location(),
            request.isAccessible(),
            request.isRoundTheClock(),
            request.workingHours() != null ? request.workingHours().stream()
                .map(dto -> new de.cyberparcel.apaches.model.WorkingHours(
                    request.id(),
                    dto.weekday(),
                    dto.openingTime(),
                    dto.closingTime()
                ))
                .collect(Collectors.toList()) : null,
            request.lockers() != null ? request.lockers().stream()
                .map(dto -> new de.cyberparcel.apaches.model.Locker(
                    request.id(),
                    dto.index(),
                    (int) dto.dimensions().width(),
                    (int) dto.dimensions().height(),
                    (int) dto.dimensions().depth(),
                    dto.isAccessible(),
                    null
                ))
                .collect(Collectors.toList()) : null
        );
    }
    
    /**
     * Convert Apache entity to ApacheResponse DTO.
     * 
     * @param apacheId the Apache ID
     * @return ApacheResponse DTO
     */
    private ApacheResponse toResponse(String apacheId) {
        return new ApacheResponse(apacheId);
    }
}