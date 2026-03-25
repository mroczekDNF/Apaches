package de.cyberparcel.apaches.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

@RestController
public class AdminController {
    Logger logger = LoggerFactory.getLogger(AdminController.class);

    @PostMapping("/v1/apaches/register")
    public String registerApache() {
        return "Not yet";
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
