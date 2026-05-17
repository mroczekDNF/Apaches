package de.cyberparcel.apaches.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import de.cyberparcel.apaches.dto.DeliveryRequest;
import de.cyberparcel.apaches.dto.IssueResponse;
import de.cyberparcel.apaches.dto.LockerAssignmentResponse;
import de.cyberparcel.apaches.dto.OrderDeadlinesResponse;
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
    public ResponseEntity<List<LockerAssignmentResponse>> requestLockers(
            @PathVariable String id,
            @RequestBody DeliveryRequest deliveryRequest) {
        
        if (id == null || id.isEmpty()) {
            throw new BadRequestException("Apache ID is required");
        }
        
        if (deliveryRequest == null || deliveryRequest.orderId() == null || deliveryRequest.orderId().isEmpty()) {
            throw new BadRequestException("Order ID is required");
        }
        
        if (deliveryRequest.packages() == null || deliveryRequest.packages().isEmpty()) {
            throw new BadRequestException("Packages list is required");
        }
        
        List<LockerAssignmentResponse> lockers = courierService.requestLockers(id, deliveryRequest);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(lockers);
    }

    /**
     * Following POST /delivery, declare the order to be delivered. The system
     * creates a secret code for this order that is required for the user to
     * open the lockers, and sets the pickup and return deadlines.
     */
    @PatchMapping("/{id}")
    public ResponseEntity<OrderDeadlinesResponse> declareOrderDelivered(
            @PathVariable String id,
            @RequestBody OrderRequest orderRequest) {
        
        if (id == null || id.isEmpty()) {
            throw new BadRequestException("Apache ID is required");
        }
        
        if (orderRequest == null || orderRequest.orderId() == null || orderRequest.orderId().isEmpty()) {
            throw new BadRequestException("Order ID is required");
        }

        OrderDeadlinesResponse response = courierService.declareOrderDelivered(id, orderRequest);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    /**
     * Force opens lockers to handle uncollected packages or delivery exceptions.
     */
    @PostMapping("/{id}/lockers")
    public ResponseEntity<List<LockerAssignmentResponse>> forceOpenLockers(
            @PathVariable String id,
            @RequestBody OrderRequest orderRequest) {
        
        if (id == null || id.isEmpty()) {
            throw new BadRequestException("Apache ID is required");
        }
        
        if (orderRequest == null || orderRequest.orderId() == null || orderRequest.orderId().isEmpty()) {
            throw new BadRequestException("Order ID is required");
        }
        
        List<LockerAssignmentResponse> lockers = courierService.forceOpenLockers(id, orderRequest);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(lockers);
    }

    /**
     * Report an issue with the apache.
     */
    @PostMapping("/{id}/reports")
    public ResponseEntity<Void> reportIssue(
            @PathVariable String id,
            @RequestBody IssueResponse issueRequest) {
        
        if (id == null || id.isEmpty()) {
            throw new BadRequestException("Apache ID is required");
        }
        
        if (issueRequest == null || issueRequest.description() == null || issueRequest.description().isEmpty()) {
            throw new BadRequestException("Issue description is required");
        }
        
        courierService.reportIssue(id, issueRequest);
        return ResponseEntity
                .status(HttpStatus.OK)
                .build();
    }
}
