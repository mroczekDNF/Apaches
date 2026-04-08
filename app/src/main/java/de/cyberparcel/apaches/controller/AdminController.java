package de.cyberparcel.apaches.controller;

import de.cyberparcel.apaches.dto.ApacheDto;
import de.cyberparcel.apaches.dto.ErrorResponse;
import de.cyberparcel.apaches.repository.ApacheRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class AdminController {
    Logger logger = LoggerFactory.getLogger(AdminController.class);
    
    private final ApacheRepository apacheRepository;
    
    public AdminController(ApacheRepository apacheRepository) {
        this.apacheRepository = apacheRepository;
    }

    @PostMapping("/v1/apaches/register")
    public ResponseEntity<?> registerApache(@RequestBody ApacheDto apacheDto) {
        try {
            logger.info("Registering new Apache with ID: {}", apacheDto.getId());
            
            // Check if Apache already exists
            if (apacheRepository.existsById(apacheDto.getId())) {
                logger.warn("Apache with ID {} already exists", apacheDto.getId());
                return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(new ErrorResponse("Apache with ID " + apacheDto.getId() + " already exists"));
            }
            
            // Validate input
            if (apacheDto.getId() == null || apacheDto.getId().trim().isEmpty()) {
                return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("Apache ID is required"));
            }
            
            if (apacheDto.getLocation() == null || apacheDto.getLocation().trim().isEmpty()) {
                return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("Location is required"));
            }
            
            // Validate working hours if not 24/7
            if (!apacheDto.isRoundTheClock() &&
                (apacheDto.getWorkingHours() == null || apacheDto.getWorkingHours().isEmpty())) {
                return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("Working hours are required for non-24/7 apaches"));
            }
            
            // Register Apache
            String apacheId = apacheRepository.registerApache(apacheDto);
            
            logger.info("Successfully registered Apache with ID: {}", apacheId);
            return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(apacheDto);
                
        } catch (Exception e) {
            logger.error("Error registering Apache: {}", e.getMessage(), e);
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Failed to register Apache: " + e.getMessage()));
        }
    }

    @DeleteMapping("/v1/apaches/{id}")
    public String deleteApache(@PathVariable String id) {
        return "Not yet";
    }

    @GetMapping("/v1/apaches/list")
    public String listRegisteredApaches() {
        return "Not yet";
    }

    @GetMapping("/v1/apaches/{id}/info")
    public String getApacheInfo(@PathVariable String id) {
        return "Not yet";
    }

    @GetMapping("/v1/apaches/reports")
    public String getApacheReports() {
        return "Not yet";
    }
}
