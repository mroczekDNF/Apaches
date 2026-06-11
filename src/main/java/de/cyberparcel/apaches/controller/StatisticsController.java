package de.cyberparcel.apaches.controller;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import de.cyberparcel.apaches.model.Statistics;
import de.cyberparcel.apaches.model.HourlyRequestStatistics;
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

    @GetMapping("/v1/stats/requests")
    public ResponseEntity<HourlyRequestStatistics> getHourlyStats(@RequestParam("timestamp") String timestampStr) {
        LocalDateTime utcTimestamp;

        try {
            OffsetDateTime odt = OffsetDateTime.parse(timestampStr);
            utcTimestamp = odt.withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
            logger.debug("Successfully parsed as OffsetDateTime. UTC representation: {}", utcTimestamp);

        } catch (DateTimeParseException e1) {
            try {
                LocalDateTime ldt = LocalDateTime.parse(timestampStr);

                utcTimestamp = ldt.atZone(ZoneId.of("Europe/Warsaw"))
                        .withZoneSameInstant(ZoneOffset.UTC)
                        .toLocalDateTime();
                logger.debug("Successfully parsed as naive LocalDateTime. Shifted to UTC: {}", utcTimestamp);

            } catch (DateTimeParseException e2) {
                logger.warn("Invalid timestamp format received: '{}'. Expected ISO-8601 format.", timestampStr);
                return ResponseEntity.badRequest().build(); // Clean 400 response
            }
        }

        logger.info("GET /v1/stats/requests?timestamp={} - Querying DB with target UTC hour: {}",
                timestampStr, utcTimestamp);

        return statisticsService.getHourlyRequestStatistics(utcTimestamp)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}