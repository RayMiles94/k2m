package com.example.order;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderRepository repository;
    private final KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;

    public OrderController(OrderRepository repository,
                           KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public OrderCreatedEvent create(@Valid @RequestBody OrderRequest request) {
        OrderEntity saved = repository.save(new OrderEntity(request.product(), request.quantity()));
        var event = new OrderCreatedEvent(saved.getId(), saved.getProduct(), saved.getQuantity());
        // key = order id: events of the same order always land in the same partition
        kafkaTemplate.send(OrderServiceApplication.TOPIC, String.valueOf(saved.getId()), event);
        return event;
    }

    @GetMapping
    public List<OrderEntity> list() {
        return repository.findAll();
    }
}
