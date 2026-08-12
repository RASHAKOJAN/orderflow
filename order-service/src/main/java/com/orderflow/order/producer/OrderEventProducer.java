package com.orderflow.order.producer;

import com.orderflow.order.config.KafkaTopicConfig;
import com.orderflow.order.entity.Order;
import com.orderflow.order.event.OrderCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class  OrderEventProducer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public OrderEventProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * The order id is used as the message key, so every event about one order
     * lands on the same partition and is therefore delivered in order.
     */
    public void publishOrderCreated(Order order) {
        OrderCreatedEvent event = OrderCreatedEvent.from(order);

        kafkaTemplate.send(KafkaTopicConfig.ORDERS_CREATED, order.getId().toString(), event)
                .whenComplete((result, failure) -> {
                    if (failure != null) {
                        log.error("Failed to publish OrderCreated for order {}", order.getId(), failure);
                        return;
                    }
                    log.info("Published OrderCreated for order {} to partition {} at offset {}",
                            order.getId(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                });
    }
}
