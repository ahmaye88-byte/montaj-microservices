package com.montaj.stage.dto;

/**
 * The part of an order that the Stage Service needs.
 * It is filled from the JSON response of the Order Service (GET /api/orders/{id});
 * the other fields of the order are ignored.
 */
public record OrderSummary(
        Long id,
        String clientName,
        String serviceType,
        String status,
        String deadline) {
}
