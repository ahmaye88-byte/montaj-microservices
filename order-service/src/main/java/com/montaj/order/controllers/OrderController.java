package com.montaj.order.controllers;

import com.montaj.order.models.Order;
import com.montaj.order.services.OrderService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * RESTful interface of the Order Service.
 *   POST /api/orders                -> Create a new order
 *   GET  /api/orders                -> Read all orders
 *   GET  /api/orders/{id}           -> Read one order
 *   GET  /api/orders/track/{token}  -> Read one order by the client's tracking link
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {      // dependency injection
        this.orderService = orderService;
    }

    /** Create: HTTP POST. Returns 201 Created and the address of the new order. */
    @PostMapping
    public ResponseEntity<Order> create(@Valid @RequestBody Order order) {
        Order saved = orderService.addOrder(order);
        return ResponseEntity
                .created(URI.create("/api/orders/" + saved.getId()))
                .body(saved);
    }

    /** Read all: HTTP GET. */
    @GetMapping
    public List<Order> readAll() {
        return orderService.getAllOrders();
    }

    /** Read one: HTTP GET. Returns 404 Not Found if the order does not exist. */
    @GetMapping("/{id}")
    public Order readOne(@PathVariable Long id) {
        return orderService.getOrderById(id);
    }

    /** Read one by the client's tracking link: HTTP GET. Returns 404 if the token is unknown. */
    @GetMapping("/track/{token}")
    public Order readByToken(@PathVariable String token) {
        return orderService.getOrderByTrackingToken(token);
    }
}
