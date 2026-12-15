package com.example.inventory;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {
    boolean existsByOrderId(Long orderId);
}
