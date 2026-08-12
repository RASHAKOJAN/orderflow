package com.orderflow.order.consumer;

import com.orderflow.order.config.KafkaTopicConfig;
import com.orderflow.order.event.InventoryResultEvent;
import com.orderflow.order.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Closes the loop: inventory-service announces what it decided, and the order
 * moves out of PENDING.
 */
@Component
public class InventoryResultConsumer {

    private static final Logger log = LoggerFactory.getLogger(InventoryResultConsumer.class);

    private final OrderService orderService;

    public InventoryResultConsumer(OrderService orderService) {
        this.orderService = orderService;
    }

    @KafkaListener(topics = KafkaTopicConfig.INVENTORY_RESULTS, groupId = "order-service")
    public void onInventoryResult(InventoryResultEvent event) {
        log.info("Inventory said {} for order {}", event.decision(), event.orderId());
        orderService.applyInventoryResult(event);
    }
}
