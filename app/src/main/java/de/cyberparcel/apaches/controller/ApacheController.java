package de.cyberparcel.apaches.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

@RestController
public class ApacheController {
    Logger logger = LoggerFactory.getLogger(AdminController.class);

    @PostMapping("/v1/a/apaches/{id}/lockers/{index}")
    public String openOrCloseLocker(@PathVariable String id, @PathVariable String index,
            @RequestHeader("openLocker") boolean openLocker) {
        return "Not yet";
    }

    @PatchMapping("v1/a/apaches/{id}/lockers/{index}")
    public String lockerWasClosed(@PathVariable String id, @PathVariable String index) {
        return "Not yet";
    }
}
