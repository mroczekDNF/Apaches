package de.cyberparcel.apaches.service;

import de.cyberparcel.apaches.entity.Apache;
import de.cyberparcel.apaches.exceptions.ConflictException;
import de.cyberparcel.apaches.exceptions.NotFoundException;
import de.cyberparcel.apaches.repository.ApacheRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ApacheService {
    
    private static final Logger logger = LoggerFactory.getLogger(ApacheService.class);
    private final ApacheRepository apacheRepository;
    
    public ApacheService(ApacheRepository apacheRepository) {
        this.apacheRepository = apacheRepository;
    }
    
    /**
     * @param request the Apache to register
     * @return ID of the registered Apache
     * @throws ConflictException if Apache with the same ID already exists
     */
    @Transactional
    public String registerApache(Apache apache) {
        logger.info("Registering Apache with ID: {} and location: {}", apache.id(), apache.location());
        
        if (apacheRepository.existsById(apache.id())) {
            logger.warn("Apache with ID {} already exists", apache.id());
            throw new ConflictException("Apache with ID " + apache.id() + " already exists");
        }
        
        String savedId = apacheRepository.save(apache);
        logger.info("Successfully registered Apache with ID: {}", savedId);
        
        return savedId;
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
    public List<Apache> listAllApaches() {
        logger.info("Retrieving all registered Apaches");
        
        return apacheRepository.findAll();
    }

    /**
     * Fetch Apache by its ID
     * @param apacheID Apache ID
     * @return Apache representing the requested apache
     * @throws NotFoundException if the Apache with the given ID does not exist
     */
    public Apache findById(String apacheId) {
        logger.info("Retrieving apache by ID: {}", apacheId);

        if (!apacheRepository.existsById(apacheId)) {
            logger.warn("Apache with ID {} does not exist", apacheId);
            throw new NotFoundException("Apache with ID " + apacheId + " does not exist");
        }

        return apacheRepository.findById(apacheId);
    }
}