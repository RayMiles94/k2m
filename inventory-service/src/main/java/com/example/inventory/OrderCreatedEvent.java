package com.example.inventory;

/** Own copy of the JSON contract: services share the message format, not a class. */
public record OrderCreatedEvent(Long orderId, String product, int quantity) {
}
