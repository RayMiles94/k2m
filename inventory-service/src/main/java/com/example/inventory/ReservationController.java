package com.example.inventory;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reservations")
public class ReservationController {

    private final StockReservationRepository repository;

    public ReservationController(StockReservationRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<StockReservation> list() {
        return repository.findAll();
    }
}
