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

    //AS: there is no service layer in this implementation.
    //For now it's fine, but the controller already has a lot of logic.
    //Introduce the service soon.
    private final ApacheRepository apacheRepository;
    
    public AdminController(ApacheRepository apacheRepository) {
        this.apacheRepository = apacheRepository;
    }

    @PostMapping("/v1/apaches/register")
    public ResponseEntity<?> registerApache(@RequestBody ApacheDto apacheDto) {
        try {
            logger.info("Registering new Apache: {}", apacheDto);
            
            // Check if Apache already exists
            //AS: wymuszenie ID na na kliencie nie jest dobrą praktyką - to powinno być zadanie systemu, aby nadać odpowiednie ID (np autincrement).
            //Do tworzenia należy użyć raczej klkasy typu "ApacheCreateRequest", która nie będzie zawierała ID.
            if (apacheRepository.existsById(apacheDto.id())) {
                logger.warn("Apache with ID {} already exists", apacheDto.id());
                return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(new ErrorResponse("Apache with ID " + apacheDto.id() + " already exists"));
            }
            
            // Validate input
            if (apacheDto.id() == null || apacheDto.id().trim().isEmpty()) {
                return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("Apache ID is required"));
            }
            
            if (apacheDto.location() == null || apacheDto.location().trim().isEmpty()) {
                return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("Location is required"));
            }
            
            // Validate working hours if not 24/7
            if (!apacheDto.isRoundTheClock() &&
                (apacheDto.workingHours() == null || apacheDto.workingHours().isEmpty())) {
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
    public ResponseEntity<?> listRegisteredApaches() {
        try {
            logger.info("Listing all registered Apaches");
            return ResponseEntity
                .status(HttpStatus.OK)
                .body(apacheRepository.listAllApaches());
        } catch (Exception e) {
            logger.error("Error listing Apaches: {}", e.getMessage(), e);
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Failed to list Apaches: " + e.getMessage()));
        }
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
