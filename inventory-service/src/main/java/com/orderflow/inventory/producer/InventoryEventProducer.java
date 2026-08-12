package com.orderflow.inventory.producer;

import com.orderflow.inventory.config.KafkaTopicConfig;
import com.orderflow.inventory.event.InventoryResultEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class InventoryEventProducer {

    private static final Logger log = LoggerFactory.getLogger(InventoryEventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public InventoryEventProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(InventoryResultEvent event) {
        kafkaTemplate.send(KafkaTopicConfig.INVENTORY_RESULTS, event.orderId().toString(), event)
                .whenComplete((result, failure) -> {
                    if (failure != null) {
                        log.error("Failed to publish {} for order {}",
                                event.decision(), event.orderId(), failure);
                        return;
                    }
                    log.info("Published {} for order {}", event.decision(), event.orderId());
                });
    }
}
