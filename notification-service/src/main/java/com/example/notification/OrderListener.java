package com.example.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderListener {

    private static final Logger log = LoggerFactory.getLogger(OrderListener.class);

    // different groupId than inventory => this service ALSO receives every message
    @KafkaListener(topics = "orders", groupId = "notification-group")
    public void onOrder(OrderCreatedEvent event) {
        log.info("[NOTIFICATION] Confirmation sent for order {} ({} x {})",
                event.orderId(), event.quantity(), event.product());
    }
}
