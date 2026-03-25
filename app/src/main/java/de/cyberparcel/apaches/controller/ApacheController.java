package de.cyberparcel.apaches.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

@RestController
public class ApacheController {
    Logger logger = LoggerFactory.getLogger(AdminController.class);

    @PostMapping("/v1/a/apaches/{id}/lockers/{index}/close")
    public String closeLocker(@PathVariable String id, @PathVariable String index) {
        return "Not yet";
    }

    @PostMapping("v1/a/apaches/{id}/lockers/{index}/open")
    public String openLocker(@PathVariable String id, @PathVariable String index) {
        return "Not yet";
    }

    @PostMapping("v1/a/apaches/{id}/lockers/{index}/was-closed")
    public String lockerWasClosed(@PathVariable String id, @PathVariable String index) {
        return "Not yet";
    }
}
