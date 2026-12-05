package com.norkadev.resilience.inventory.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.norkadev.resilience.inventory.domain.StockReservation;

public interface StockReservationRepository extends JpaRepository<StockReservation, UUID> {

    Optional<StockReservation> findByOrderId(UUID orderId);

    boolean existsByOrderId(UUID orderId);
}
