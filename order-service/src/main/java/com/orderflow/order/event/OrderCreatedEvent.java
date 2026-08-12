package com.orderflow.order.event;

import com.orderflow.order.entity.Order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * The contract other services depend on. Once this is published it belongs to
 * every consumer, so fields may be added but never renamed or removed.
 *
 * <p>{@code eventId} exists so consumers can recognise a message they have
 * already handled. Kafka guarantees at-least-once delivery, which means the
 * same event can legitimately arrive twice.
 */
public record OrderCreatedEvent(
        UUID eventId,
        UUID orderId,
        String customerEmail,
        String productSku,
        int quantity,
        BigDecimal totalPrice,
        Instant occurredAt
) {

    public static OrderCreatedEvent from(Order order) {
        return new OrderCreatedEvent(
                UUID.randomUUID(),
                order.getId(),
                order.getCustomerEmail(),
                order.getProductSku(),
                order.getQuantity(),
                order.getTotalPrice(),
                Instant.now()
        );
    }
}
