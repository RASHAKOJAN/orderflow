package com.orderflow.order.dto;

import com.orderflow.order.entity.Order;
import com.orderflow.order.entity.OrderStatus;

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
        String rejectionReason,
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
                order.getRejectionReason(),
                order.getCreatedAt()
        );
    }
}
