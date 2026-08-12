package com.orderflow.order;

import com.orderflow.order.config.KafkaTopicConfig;
import com.orderflow.order.dto.CreateOrderRequest;
import com.orderflow.order.dto.OrderResponse;
import com.orderflow.order.entity.OrderStatus;
import com.orderflow.order.repository.OrderRepository;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the whole service against a real PostgreSQL and a real Kafka, each in a
 * container that Testcontainers starts before the tests and throws away after.
 *
 * <p>Nothing here is mocked, so a broken serializer or a wrong column type
 * fails the build rather than surviving until deployment.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
class OrderApiIntegrationTest {

    /**
     * {@code @ServiceConnection} is what removes the boilerplate: Spring reads
     * the container's random host port and rewrites spring.datasource.url and
     * spring.kafka.bootstrap-servers to match.
     */
    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Container
    @ServiceConnection
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.1.0");

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private OrderRepository orders;

    @Test
    void placingAnOrderPersistsItAndPublishesAnEvent() {
        try (KafkaConsumer<String, String> consumer = newConsumer()) {
            consumer.subscribe(List.of(KafkaTopicConfig.ORDERS_CREATED));
            consumer.poll(Duration.ofMillis(500));

            CreateOrderRequest request =
                    new CreateOrderRequest("buyer@example.com", "MOUSE", 3, new BigDecimal("75.00"));

            ResponseEntity<OrderResponse> response =
                    rest.postForEntity("/orders", request, OrderResponse.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            OrderResponse created = response.getBody();
            assertThat(created).isNotNull();
            assertThat(created.status()).isEqualTo(OrderStatus.PENDING);

            assertThat(orders.findById(created.id()))
                    .as("the order should be in the database")
                    .isPresent();

            ConsumerRecord<String, String> event = awaitEventWithKey(consumer, created.id().toString());
            assertThat(event.value())
                    .contains("\"productSku\":\"MOUSE\"")
                    .contains("\"quantity\":3")
                    .contains("\"orderId\":\"" + created.id() + "\"");
        }
    }

    @Test
    void invalidPayloadIsRejectedBeforeItReachesTheDatabase() {
        long before = orders.count();

        CreateOrderRequest invalid =
                new CreateOrderRequest("not-an-email", "", 0, new BigDecimal("-1.00"));

        ResponseEntity<String> response = rest.postForEntity("/orders", invalid, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(orders.count()).isEqualTo(before);
    }

    private KafkaConsumer<String, String> newConsumer() {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        // A fresh group per run, so the test never inherits committed offsets
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new KafkaConsumer<>(props);
    }

    private ConsumerRecord<String, String> awaitEventWithKey(KafkaConsumer<String, String> consumer, String key) {
        long deadline = System.currentTimeMillis() + Duration.ofSeconds(20).toMillis();
        while (System.currentTimeMillis() < deadline) {
            ConsumerRecords<String, String> batch = consumer.poll(Duration.ofMillis(500));
            for (ConsumerRecord<String, String> record : batch) {
                if (key.equals(record.key())) {
                    return record;
                }
            }
        }
        throw new AssertionError("No event with key " + key + " arrived within 20 seconds");
    }
}
