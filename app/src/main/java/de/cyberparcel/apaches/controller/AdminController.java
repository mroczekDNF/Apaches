package de.cyberparcel.apaches.controller;


import org.slf4j.Logger; // Change this import
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

@RestController
public class AdminController {
    Logger logger = LoggerFactory.getLogger(AdminController.class);

    @GetMapping("/v1/apaches/list")
    public String listRegisteredApaches() {
        return "Not yet";
    }
}
