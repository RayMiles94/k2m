package com.example.notification;

public record OrderCreatedEvent(Long orderId, String product, int quantity) {
}
