package com.montaj.order.services;

import com.montaj.order.models.Order;
import com.montaj.order.repositories.OrderRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Business layer of the Order Service.
 * The controller only receives HTTP requests; the work on the data is done here,
 * and the repository talks to the database (order_db).
 */
@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {   // dependency injection
        this.orderRepository = orderRepository;
    }

    public Order addOrder(Order order) {
        return orderRepository.save(order);
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    /** Throws 404 Not Found if the order does not exist. */
    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order " + id + " not found"));
    }

    /** The order of a client's tracking link. Throws 404 if the token is unknown. */
    public Order getOrderByTrackingToken(String token) {
        return orderRepository.findByTrackingToken(token)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tracking link not found"));
    }
}
