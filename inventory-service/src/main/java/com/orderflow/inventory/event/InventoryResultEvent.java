package com.orderflow.inventory.event;

import java.time.Instant;
import java.util.UUID;

/** The answer this service publishes back for every order it handles. */
public record InventoryResultEvent(
        UUID eventId,
        UUID orderId,
        String productSku,
        int quantity,
        InventoryDecision decision,
        String reason,
        Instant occurredAt
) {

    public static InventoryResultEvent reserved(UUID orderId, String sku, int quantity) {
        return new InventoryResultEvent(
                UUID.randomUUID(), orderId, sku, quantity,
                InventoryDecision.RESERVED, null, Instant.now());
    }

    public static InventoryResultEvent rejected(UUID orderId, String sku, int quantity, String reason) {
        return new InventoryResultEvent(
                UUID.randomUUID(), orderId, sku, quantity,
                InventoryDecision.REJECTED, reason, Instant.now());
    }
}
