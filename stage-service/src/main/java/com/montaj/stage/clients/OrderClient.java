package com.montaj.stage.clients;

import com.montaj.stage.dto.OrderSummary;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

/**
 * Calls the Order Service using the RESTful protocol (HTTP GET + JSON).
 * "order-service" is the service NAME, not an address: the load-balanced RestClient
 * asks the Discovery Server where order-service is running.
 */
@Component
public class OrderClient {

    private final RestClient restClient;

    public OrderClient(RestClient.Builder loadBalancedBuilder) {
        this.restClient = loadBalancedBuilder.baseUrl("http://order-service").build();
    }

    /** GET http://order-service/api/orders/{id} */
    public OrderSummary getOrder(Long orderId) {
        try {
            return restClient.get()
                    .uri("/api/orders/{id}", orderId)
                    .retrieve()
                    .body(OrderSummary.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Order " + orderId + " not found in the Order Service");
        } catch (RestClientException | IllegalStateException e) {
            // the Order Service is down, too slow, or not registered in the Discovery Server
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Order Service is not available, please try again later");
        }
    }
}
