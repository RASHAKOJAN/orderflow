package com.orderflow.inventory.service;

import com.orderflow.inventory.entity.InventoryItem;
import com.orderflow.inventory.entity.ProcessedEvent;
import com.orderflow.inventory.event.InventoryResultEvent;
import com.orderflow.inventory.event.OrderCreatedEvent;
import com.orderflow.inventory.producer.InventoryEventProducer;
import com.orderflow.inventory.repository.InventoryItemRepository;
import com.orderflow.inventory.repository.ProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryItemRepository items;
    private final ProcessedEventRepository processedEvents;
    private final InventoryEventProducer producer;

    public InventoryService(InventoryItemRepository items,
                            ProcessedEventRepository processedEvents,
                            InventoryEventProducer producer) {
        this.items = items;
        this.processedEvents = processedEvents;
        this.producer = producer;
    }

    /**
     * Reserves stock for an order.
     *
     * <p>Recording the event id and decrementing the stock happen in the same
     * transaction, so the service can never end up having decremented stock
     * without remembering that it did.
     */
    @Transactional
    public void handleOrderCreated(OrderCreatedEvent event) {
        if (processedEvents.existsById(event.eventId())) {
            log.info("Event {} already handled, skipping", event.eventId());
            return;
        }
        processedEvents.save(new ProcessedEvent(event.eventId()));

        Optional<InventoryItem> found = items.findById(event.productSku());
        if (found.isEmpty()) {
            log.warn("Unknown sku {} on order {}", event.productSku(), event.orderId());
            producer.publish(InventoryResultEvent.rejected(
                    event.orderId(), event.productSku(), event.quantity(), "Unknown sku"));
            return;
        }

        InventoryItem item = found.get();
        if (!item.canReserve(event.quantity())) {
            log.warn("Only {} left of {}, order {} wanted {}",
                    item.getAvailableQuantity(), item.getSku(), event.orderId(), event.quantity());
            producer.publish(InventoryResultEvent.rejected(
                    event.orderId(), event.productSku(), event.quantity(), "Insufficient stock"));
            return;
        }

        item.reserve(event.quantity());
        log.info("Reserved {} of {} for order {}, {} left",
                event.quantity(), item.getSku(), event.orderId(), item.getAvailableQuantity());
        producer.publish(InventoryResultEvent.reserved(
                event.orderId(), event.productSku(), event.quantity()));
    }

    @Transactional(readOnly = true)
    public List<InventoryItem> findAll() {
        return items.findAll();
    }
}
