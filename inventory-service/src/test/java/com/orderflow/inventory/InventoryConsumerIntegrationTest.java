package com.orderflow.inventory;

import com.orderflow.inventory.config.KafkaTopicConfig;
import com.orderflow.inventory.entity.InventoryItem;
import com.orderflow.inventory.event.OrderCreatedEvent;
import com.orderflow.inventory.repository.InventoryItemRepository;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import org.apache.kafka.clients.admin.NewTopic;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Proves the two behaviours that make this consumer safe: it reserves stock
 * when an order arrives, and it does nothing at all when the same event
 * arrives a second time.
 *
 * <p>The duplicate case is not hypothetical. Kafka guarantees at-least-once
 * delivery, so a consumer that crashes after doing its work but before
 * committing its offset will receive the same event again on restart.
 */
@SpringBootTest
@Testcontainers
class InventoryConsumerIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Container
    @ServiceConnection
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.1.0");

    /**
     * The service only declares the topic it publishes to. The input topic is
     * declared here so it exists before the listener subscribes — otherwise the
     * consumer waits for a metadata refresh and the test times out.
     */
    @TestConfiguration
    static class InputTopic {
        @Bean
        NewTopic ordersCreatedTopic() {
            return TopicBuilder.name(KafkaTopicConfig.ORDERS_CREATED).partitions(1).replicas(1).build();
        }
    }

    @Autowired
    private InventoryItemRepository items;

    @Autowired
    private KafkaTemplate<String, Object> kafka;

    @Test
    void reservesStockWhenAnOrderArrives() {
        items.save(new InventoryItem("TEST-MOUSE", 10));

        UUID orderId = UUID.randomUUID();
        OrderCreatedEvent event = new OrderCreatedEvent(UUID.randomUUID(), orderId, "TEST-MOUSE", 3);

        kafka.send(KafkaTopicConfig.ORDERS_CREATED, orderId.toString(), event);

        await().atMost(30, TimeUnit.SECONDS)
                .untilAsserted(() -> assertThat(stockOf("TEST-MOUSE")).isEqualTo(7));
    }

    @Test
    void handlesTheSameEventTwiceWithoutReservingTwice() {
        items.save(new InventoryItem("TEST-KEYBOARD", 10));

        UUID orderId = UUID.randomUUID();
        // Same eventId both times — this is what marks it as a redelivery
        OrderCreatedEvent event = new OrderCreatedEvent(UUID.randomUUID(), orderId, "TEST-KEYBOARD", 4);

        kafka.send(KafkaTopicConfig.ORDERS_CREATED, orderId.toString(), event);
        await().atMost(30, TimeUnit.SECONDS)
                .untilAsserted(() -> assertThat(stockOf("TEST-KEYBOARD")).isEqualTo(6));

        kafka.send(KafkaTopicConfig.ORDERS_CREATED, orderId.toString(), event);

        // Without idempotency the stock would slide to 2. Hold the assertion for
        // several seconds so a late second reservation still fails the test.
        await().during(6, TimeUnit.SECONDS)
                .atMost(20, TimeUnit.SECONDS)
                .until(() -> stockOf("TEST-KEYBOARD") == 6);
    }

    @Test
    void rejectsAnOrderItCannotFulfil() {
        items.save(new InventoryItem("TEST-MONITOR", 1));

        UUID orderId = UUID.randomUUID();
        OrderCreatedEvent event = new OrderCreatedEvent(UUID.randomUUID(), orderId, "TEST-MONITOR", 5);

        try (KafkaConsumer<String, String> results = newConsumer()) {
            results.subscribe(List.of(KafkaTopicConfig.INVENTORY_RESULTS));
            results.poll(Duration.ofMillis(500));

            kafka.send(KafkaTopicConfig.ORDERS_CREATED, orderId.toString(), event);

            ConsumerRecord<String, String> result = awaitResultFor(results, orderId);
            assertThat(result.value())
                    .contains("\"decision\":\"REJECTED\"")
                    .contains("Insufficient stock");
        }

        assertThat(stockOf("TEST-MONITOR"))
                .as("a rejected order must not touch the stock level")
                .isEqualTo(1);
    }

    private int stockOf(String sku) {
        return items.findById(sku).orElseThrow().getAvailableQuantity();
    }

    private KafkaConsumer<String, String> newConsumer() {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new KafkaConsumer<>(props);
    }

    private ConsumerRecord<String, String> awaitResultFor(KafkaConsumer<String, String> consumer, UUID orderId) {
        long deadline = System.currentTimeMillis() + Duration.ofSeconds(30).toMillis();
        while (System.currentTimeMillis() < deadline) {
            for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                if (record.value().contains(orderId.toString())) {
                    return record;
                }
            }
        }
        throw new AssertionError("No inventory result for order " + orderId + " within 30 seconds");
    }
}
