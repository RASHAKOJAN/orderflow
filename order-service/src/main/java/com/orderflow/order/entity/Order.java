package com.orderflow.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A customer order. "order" is a reserved word in SQL, so the table is named "orders".
 */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String customerEmail;

    @Column(nullable = false)
    private String productSku;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private BigDecimal totalPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    /** Only set when the order is rejected, so it stays nullable. */
    @Column
    private String rejectionReason;

    /** Required by JPA — never call this yourself. */
    protected Order() {
    }

    public Order(String customerEmail, String productSku, int quantity, BigDecimal totalPrice) {
        this.id = UUID.randomUUID();
        this.customerEmail = customerEmail;
        this.productSku = productSku;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.status = OrderStatus.PENDING;
        this.createdAt = Instant.now();
    }

    /**
     * State changes live on the entity rather than in the service, so an order
     * can never be moved into a state it does not allow.
     */
    public void confirm() {
        requirePending();
        this.status = OrderStatus.CONFIRMED;
    }

    public void reject(String reason) {
        requirePending();
        this.status = OrderStatus.REJECTED;
        this.rejectionReason = reason;
    }

    private void requirePending() {
        if (status != OrderStatus.PENDING) {
            throw new IllegalStateException("Order " + id + " is already " + status);
        }
    }

    public boolean isPending() {
        return status == OrderStatus.PENDING;
    }

    public UUID getId() {
        return id;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public String getProductSku() {
        return productSku;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
