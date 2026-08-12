package com.orderflow.order.event;

import com.orderflow.order.entity.Order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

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
