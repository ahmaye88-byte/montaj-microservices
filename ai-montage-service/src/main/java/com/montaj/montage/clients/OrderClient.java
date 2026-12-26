package com.montaj.montage.clients;

import com.montaj.montage.dto.OrderSummary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** Reads an order from the Order Service (REST, HTTP GET + JSON). Domain coupling only: read, never write. */
@Component
public class OrderClient {

    private final RestClient restClient;

    public OrderClient(RestClient.Builder loadBalancedBuilder) {
        this.restClient = loadBalancedBuilder.baseUrl("http://order-service").build();
    }

    /** GET http://order-service/api/orders/{id} */
    public OrderSummary getOrder(Long orderId) {
        try {
            return restClient.get().uri("/api/orders/{id}", orderId).retrieve().body(OrderSummary.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Order " + orderId + " not found in the Order Service");
        } catch (RestClientException | IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Order Service is not available, please try again later");
        }
    }
}
