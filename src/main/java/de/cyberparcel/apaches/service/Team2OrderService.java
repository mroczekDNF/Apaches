package de.cyberparcel.apaches.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import de.cyberparcel.apaches.client.orders.Team2OrderResponse;
import de.cyberparcel.apaches.exceptions.BadRequestException;
import de.cyberparcel.apaches.exceptions.ForbiddenException;
import de.cyberparcel.apaches.exceptions.NotFoundException;

@Service
public class Team2OrderService {

    private static final String ORDER_PATH = "/orders/{orderId}";

    private static final Logger logger = LoggerFactory.getLogger(Team2OrderService.class);

    private final RestClient ordersRestClient;

    public Team2OrderService(@Qualifier("ordersRestClient") RestClient ordersRestClient) {
        this.ordersRestClient = ordersRestClient;
    }

    public Team2OrderResponse getOrder(String orderId) {
        logger.info("Fetching order {} from team2", orderId);

        return ordersRestClient.get()
                .uri(ORDER_PATH, orderId)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .onStatus(status -> status.isSameCodeAs(HttpStatus.NOT_FOUND), (request, response) -> {
                    throw new NotFoundException("Order not found: " + orderId);
                })
                .onStatus(status -> status.isSameCodeAs(HttpStatus.BAD_REQUEST), (request, response) -> {
                    throw new BadRequestException("Invalid order id: " + orderId);
                })
                .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                    throw new ForbiddenException("Cannot access order: " + orderId);
                })
                .body(Team2OrderResponse.class);
    }
}
