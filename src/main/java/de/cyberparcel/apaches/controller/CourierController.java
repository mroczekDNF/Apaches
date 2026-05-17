package de.cyberparcel.apaches.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import de.cyberparcel.apaches.dto.LockerAssignmentResponse;
import de.cyberparcel.apaches.dto.OrderRequest;
import de.cyberparcel.apaches.exceptions.BadRequestException;
import de.cyberparcel.apaches.service.CourierService;

@RestController
@RequestMapping("/v1/c/apaches")
public class CourierController {
    Logger logger = LoggerFactory.getLogger(CourierController.class);

    private final CourierService courierService;
    
    public CourierController(CourierService courierService) {
        this.courierService = courierService;
    }

    /**
     * Request a list of lockers that can fit all of the packages of an order.
     * The system opens the returned lockers.
     */
    @PostMapping("/{id}")
    public String requestLockers(@PathVariable String id) {
        // TODO: implement
        return "Not yet";
    }

    /**
     * Following POST /delivery, declare the order to be delivered. The system
     * creates a secret code for this order that is required for the user to
     * open the lockers, and sets the pickup and return deadlines.
     */
    @PatchMapping("/{id}")
    public String declareOrderDelivered(@PathVariable String id, @RequestBody OrderRequest orderRequest) {
        if (id == null || id.isEmpty()) {
            throw new BadRequestException("Apache ID is required");
        }
        
        if (orderRequest == null || orderRequest.orderId() == null || orderRequest.orderId().isEmpty()) {
            throw new BadRequestException("Order ID is required");
        }

        courierService.declareOrderDelivered(id);
        
        return "Not yet";
    }

    /**
     * Force opens lockers to handle uncollected packages or delivery exceptions.
     */
    @PostMapping("/{id}/lockers")
    public List<LockerAssignmentResponse> forceOpenLockers(@PathVariable String id, @RequestBody OrderRequest orderRequest) {
        if (id == null || id.isEmpty()) {
            throw new BadRequestException("Apache ID is required");
        }
        
        if (orderRequest == null || orderRequest.orderId() == null || orderRequest.orderId().isEmpty()) {
            throw new BadRequestException("Order ID is required");
        }
        
        return courierService.forceOpenLockers(id, orderRequest);
    }

    /**
     * Report an issue with the apache.
     */
    @PostMapping("/{id}/reports")
    public String reportIssue(@PathVariable String id) {
        // TODO: implement
        return "Not yet";
    }
}
