package com.orderflow.order.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Auto-creation is disabled on the broker, so topics are declared here instead.
 * Spring creates any missing ones at startup, which keeps a fresh checkout
 * working without manual setup.
 */
@Configuration
public class KafkaTopicConfig {

    public static final String ORDERS_CREATED = "orders.created";

    @Bean
    public NewTopic ordersCreatedTopic() {
        return TopicBuilder.name(ORDERS_CREATED)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
