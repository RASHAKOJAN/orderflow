package com.orderflow.order.service;

import com.orderflow.order.dto.CreateOrderRequest;
import com.orderflow.order.entity.Order;
import com.orderflow.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Business logic for orders. Publishing the OrderCreated event to Kafka will
 * happen here too, once the REST and persistence layers are proven to work.
 */
@Service
public class OrderService {

    private final OrderRepository repository;

    public OrderService(OrderRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Order placeOrder(CreateOrderRequest request) {
        Order order = new Order(
                request.customerEmail(),
                request.productSku(),
                request.quantity(),
                request.totalPrice()
        );
        return repository.save(order);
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
