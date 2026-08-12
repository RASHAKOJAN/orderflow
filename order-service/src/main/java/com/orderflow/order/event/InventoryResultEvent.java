package com.orderflow.order.event;

import java.util.UUID;

/**
 * This service's view of what inventory-service publishes. Only the fields
 * needed to decide the order's fate are declared; the rest of the JSON is
 * ignored.
 *
 * <p>{@code decision} is a String rather than an enum on purpose. If inventory
 * ever introduces a third outcome, an enum would fail to deserialize and the
 * listener would break on a message it could otherwise have skipped safely.
 */
public record InventoryResultEvent(
        UUID eventId,
        UUID orderId,
        String decision,
        String reason
) {

    public static final String RESERVED = "RESERVED";
    public static final String REJECTED = "REJECTED";
}
