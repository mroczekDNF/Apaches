package de.cyberparcel.apaches.controller;

import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import de.cyberparcel.apaches.model.Statistics;
import de.cyberparcel.apaches.service.StatisticsService;

@RestController
public class StatisticsController {
    private static final Logger logger = LoggerFactory.getLogger(StatisticsController.class);
    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping("/v1/stats")
    public Statistics getStats(@RequestParam(required = false) LocalDate date) {
        if (date != null) {
            logger.info("GET /v1/stats?date={} - Fetching statistics for specific date", date);
            return statisticsService.getStatsByDate(date);
        }
        
        logger.info("GET /v1/stats - Fetching statistics for today");
        return statisticsService.getStats();
    }
}

