package de.cyberparcel.apaches.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

@RestController
public class CourierController {
    Logger logger = LoggerFactory.getLogger(AdminController.class);

    @PostMapping("/v1/c/apaches/{id}/deliver")
    public String requestLockersForOrder(@PathVariable String id) {
        return "Not yet";
    }

    @PostMapping("/v1/c/apaches/{id}/deliver-confirm")
    public String declareOrderDelivered(@PathVariable String id) {
        return "Not yet";
    }

    @PostMapping("/v1/c/apaches/{id}/cancel")
    public String cancelOrderDelivery(@PathVariable String id) {
        return "Not yet";
    }

    @PostMapping("/v1/c/apaches/{id}/report-issue")
    public String reportIssue(@PathVariable String id) {
        return "Not yet";
    }
}
