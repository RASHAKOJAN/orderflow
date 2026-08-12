package com.orderflow.order.service;

import com.orderflow.order.dto.CreateOrderRequest;
import com.orderflow.order.entity.Order;
import com.orderflow.order.event.InventoryResultEvent;
import com.orderflow.order.producer.OrderEventProducer;
import com.orderflow.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Business logic for orders. */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository repository;
    private final OrderEventProducer eventProducer;

    public OrderService(OrderRepository repository, OrderEventProducer eventProducer) {
        this.repository = repository;
        this.eventProducer = eventProducer;
    }

    /**
     * Saves the order, then announces it.
     *
     * <p>Note the gap: the save and the publish are not one atomic step. If the
     * process dies between them, the order exists but nobody is ever told about
     * it. The transactional outbox pattern closes this, and is deliberately left
     * for a later phase so the problem is visible first.
     */
    @Transactional
    public Order placeOrder(CreateOrderRequest request) {
        Order order = new Order(
                request.customerEmail(),
                request.productSku(),
                request.quantity(),
                request.totalPrice()
        );
        Order saved = repository.save(order);
        eventProducer.publishOrderCreated(saved);
        return saved;
    }

    /**
     * Applies inventory's verdict to the order.
     *
     * <p>The PENDING check is what makes this safe against redelivery: a second
     * copy of the same verdict finds the order already decided and does nothing.
     * No processed-event table is needed here, because the order's own state
     * already records whether the work was done.
     */
    @Transactional
    public void applyInventoryResult(InventoryResultEvent event) {
        Order order = repository.findById(event.orderId()).orElse(null);
        if (order == null) {
            log.warn("Inventory result for unknown order {}", event.orderId());
            return;
        }
        if (!order.isPending()) {
            log.info("Order {} is already decided, ignoring {}", order.getId(), event.decision());
            return;
        }

        if (InventoryResultEvent.RESERVED.equals(event.decision())) {
            order.confirm();
        } else if (InventoryResultEvent.REJECTED.equals(event.decision())) {
            order.reject(event.reason());
        } else {
            log.warn("Unknown decision {} for order {}, leaving it pending",
                    event.decision(), order.getId());
        }
    }

    @Transactional(readOnly = true)
    public List<Order> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Order> findById(UUID id) {
        return repository.findById(id);
    }
}
