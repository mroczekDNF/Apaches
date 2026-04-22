package de.cyberparcel.apaches.controller;

import de.cyberparcel.apaches.dto.ApacheRegistrationRequest;
import de.cyberparcel.apaches.dto.ApacheRegistrationResponse;
import de.cyberparcel.apaches.entity.WorkingHoursModel;
import de.cyberparcel.apaches.exceptions.BadRequestException;
import de.cyberparcel.apaches.service.ApacheService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class AdminController {
    
    private static final Logger logger = LoggerFactory.getLogger(AdminController.class);

    //AS: there is no service layer in this implementation.
    //For now it's fine, but the controller already has a lot of logic.
    //Introduce the service soon.
    //UPDATE: Service layer has been introduced - ApacheService now handles business logic
    private final ApacheService apacheService;
    
    public AdminController(ApacheService apacheService) {
        this.apacheService = apacheService;
    }

    @PostMapping("/v1/apaches")
    public ResponseEntity<ApacheRegistrationResponse> registerApache(@RequestBody ApacheRegistrationRequest request) {
        logger.info("Received request to register Apache: {}", request);
        
        //AS: wymuszenie ID na na kliencie nie jest dobrą praktyką - to powinno być zadanie systemu, aby nadać odpowiednie ID (np autincrement).
        //Do tworzenia należy użyć raczej klkasy typu "ApacheCreateRequest", która nie będzie zawierała ID.
        // UPDATE: Now client provides ID in the request payload
        //
        // UPDATE_2:
        //      Apacze dodaje administrator, nie klient. Pomysł był taki, że ID będą w pewien sposób powiązane z lokalizacją paczkomatu (np KR-1245 - Kraków, ...).
        //      Nie chcemy narzucać swoich reguł administratorowi - dlatego zostawimy ID w requescie.
        if (request.id() == null || request.id().trim().isEmpty()) {
            throw new BadRequestException("Apache ID is required");
        }
        
        if (request.location() == null || request.location().trim().isEmpty()) {
            throw new BadRequestException("Location is required");
        }
        
        if (request.workingHoursModel() == WorkingHoursModel.WORKING_DAYS &&
            (request.workingHours() == null || request.workingHours().isEmpty())) {
            throw new BadRequestException("Working hours are required for non-24/7 apaches");
        }
        
        ApacheRegistrationResponse response = apacheService.registerApache(request);
        
        logger.info("Successfully registered Apache with ID: {}", response.id());
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    @DeleteMapping("/v1/apaches/{id}")
    public ResponseEntity<Void> deleteApache(@PathVariable String id) {
        logger.info("Received request to unregister Apache with ID: {}", id);

        // TODO security
        apacheService.unregisterApache(id);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/v1/apaches")
    public ResponseEntity<List<ApacheRegistrationResponse>> listRegisteredApaches() {
        logger.info("Received request to list all registered Apaches");
        
        List<ApacheRegistrationResponse> apaches = apacheService.listAllApaches();
        
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(apaches);
    }

    @GetMapping("/v1/apaches/{id}")
    public String getApacheInfo(@PathVariable String id) {
        return "Not yet";
    }

    @GetMapping("/v1/apaches/reports")
    public String getApacheReports() {
        return "Not yet";
    }
}
