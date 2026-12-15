package com.example.inventory;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stock_reservations", uniqueConstraints = @UniqueConstraint(columnNames = "orderId"))
public class StockReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long orderId;

    @Column(nullable = false)
    private String product;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private Instant reservedAt = Instant.now();

    protected StockReservation() {}

    public StockReservation(Long orderId, String product, int quantity) {
        this.orderId = orderId;
        this.product = product;
        this.quantity = quantity;
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public String getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public Instant getReservedAt() { return reservedAt; }
}
