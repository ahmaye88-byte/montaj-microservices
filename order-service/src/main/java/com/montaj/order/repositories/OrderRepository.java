package com.montaj.order.repositories;

import com.montaj.order.models.Order;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for orders. Spring Data creates the SQL (insert, select ...) for us. */
public interface OrderRepository extends JpaRepository<Order, Long> {

    /** Finds the order of a client's tracking link. */
    Optional<Order> findByTrackingToken(String trackingToken);
}
