package com.orderflow.order.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * What a client is allowed to send. Deliberately separate from the Order entity
 * so callers cannot set the id, the status or the timestamp.
 */
public record CreateOrderRequest(

        @NotBlank(message = "customerEmail is required")
        @Email(message = "customerEmail must be a valid email address")
        String customerEmail,

        @NotBlank(message = "productSku is required")
        String productSku,

        @Min(value = 1, message = "quantity must be at least 1")
        int quantity,

        @NotNull(message = "totalPrice is required")
        @DecimalMin(value = "0.01", message = "totalPrice must be greater than zero")
        BigDecimal totalPrice
) {
}
