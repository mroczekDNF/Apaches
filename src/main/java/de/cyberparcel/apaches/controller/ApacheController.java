package de.cyberparcel.apaches.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import de.cyberparcel.apaches.dto.LockerOperationRequest;

@RestController
public class ApacheController {
    Logger logger = LoggerFactory.getLogger(AdminController.class);

    @PostMapping("/v1/a/apaches/{id}/lockers/{index}")
    public String openOrCloseLocker(@PathVariable String id, @PathVariable String index,
            @RequestBody LockerOperationRequest operation) {
        return "Not yet";
    }

    @PostMapping("v1/a/apaches/{id}/lockers/{index}/auto-close")
    public String lockerWasClosed(@PathVariable String id, @PathVariable String index) {
        return "Not yet";
    }
}
