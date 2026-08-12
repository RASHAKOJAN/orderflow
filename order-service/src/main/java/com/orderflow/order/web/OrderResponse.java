package com.orderflow.order.web;

import com.orderflow.order.domain.Order;
import com.orderflow.order.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** What we send back to the client. */
public record OrderResponse(
        UUID id,
        String customerEmail,
        String productSku,
        int quantity,
        BigDecimal totalPrice,
        OrderStatus status,
        Instant createdAt
) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerEmail(),
                order.getProductSku(),
                order.getQuantity(),
                order.getTotalPrice(),
                order.getStatus(),
                order.getCreatedAt()
        );
    }
}
