package de.cyberparcel.apaches.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

@RestController
public class UserController {
    Logger logger = LoggerFactory.getLogger(AdminController.class);

    @PostMapping("/v1/u/apaches/{id}/receive-code")
    public String receiveCode(@PathVariable String id) {
        return "Not yet";
    }

    @PostMapping("/v1/u/apaches/{id}/receive")
    public String receiveOrder(@PathVariable String id) {
        return "Not yet";
    }

    @PostMapping("/v1/u/apaches/{id}/report-issue")
    public String reportIssue(@PathVariable String id) {
        return "Not yet";
    }
}
