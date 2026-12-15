package com.example.inventory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderListener {

    private static final Logger log = LoggerFactory.getLogger(OrderListener.class);

    private final StockReservationRepository repository;

    public OrderListener(StockReservationRepository repository) {
        this.repository = repository;
    }

    @KafkaListener(topics = "orders", groupId = "inventory-group")
    public void onOrder(OrderCreatedEvent event) {
        // idempotent: Kafka delivers at-least-once, so ignore duplicates
        if (repository.existsByOrderId(event.orderId())) {
            log.info("[INVENTORY] Order {} already processed, skipping", event.orderId());
            return;
        }
        repository.save(new StockReservation(event.orderId(), event.product(), event.quantity()));
        log.info("[INVENTORY] Reserved {} x {} for order {}",
                event.quantity(), event.product(), event.orderId());
    }
}
