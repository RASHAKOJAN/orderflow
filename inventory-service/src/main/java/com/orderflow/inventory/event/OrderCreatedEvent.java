package com.orderflow.inventory.event;

import java.util.UUID;

/**
 * This service's own view of the event, deliberately not shared with
 * order-service through a common library.
 *
 * <p>A shared jar would mean every schema change forces all services to
 * upgrade together, which defeats the point of separating them. Only the
 * fields this service actually needs are declared here; unknown JSON fields
 * are ignored.
 */
public record OrderCreatedEvent(
        UUID eventId,
        UUID orderId,
        String productSku,
        int quantity
) {
}
