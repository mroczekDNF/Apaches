package de.cyberparcel.apaches.filters;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import de.cyberparcel.apaches.service.StatisticsService;

@Component
public class RequestStatisticsFilter extends OncePerRequestFilter {
    private static final Logger logger = LoggerFactory.getLogger(RequestStatisticsFilter.class);
    private final StatisticsService statisticsService;

    public RequestStatisticsFilter(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        try {
            filterChain.doFilter(request, response);
        } finally {
            int status = response.getStatus();

            if (status >= 400) {
                logger.debug("Request to {} failed with status {}. Incrementing failed metrics.",
                        request.getRequestURI(), status);
                statisticsService.incrementFailedRequests();
            } else {
                logger.debug("Request to {} succeeded with status {}. Incrementing success metrics.",
                        request.getRequestURI(), status);
                statisticsService.incrementSuccessfulRequests();
            }
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/actuator") || path.startsWith("/favicon.ico") || path.startsWith("/openapi.yaml")
                || path.startsWith("/swagger-ui") || path.startsWith("/v1/stats");
    }
}