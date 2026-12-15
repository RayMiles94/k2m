package com.example.order;

/** JSON contract published on the "orders" topic. */
public record OrderCreatedEvent(Long orderId, String product, int quantity) {
}
