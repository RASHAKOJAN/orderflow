package com.orderflow.order.repository;

import com.orderflow.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data generates the implementation at startup — save, findById, findAll
 * and friends all come for free from JpaRepository.
 */
public interface OrderRepository extends JpaRepository<Order, UUID> {
}
