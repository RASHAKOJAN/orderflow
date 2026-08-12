package com.orderflow.inventory.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    public static final String ORDERS_CREATED = "orders.created";
    public static final String INVENTORY_RESULTS = "inventory.results";

    @Bean
    public NewTopic inventoryResultsTopic() {
        return TopicBuilder.name(INVENTORY_RESULTS)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
