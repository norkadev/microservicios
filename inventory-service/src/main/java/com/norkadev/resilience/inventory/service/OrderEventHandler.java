package com.norkadev.resilience.inventory.service;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.norkadev.resilience.inventory.domain.InventoryItem;
import com.norkadev.resilience.inventory.domain.ProcessedEvent;
import com.norkadev.resilience.inventory.domain.RejectionReason;
import com.norkadev.resilience.inventory.domain.StockReservation;
import com.norkadev.resilience.inventory.messaging.config.RabbitTopology;
import com.norkadev.resilience.inventory.messaging.event.OrderCancelled;
import com.norkadev.resilience.inventory.messaging.event.OrderCreated;
import com.norkadev.resilience.inventory.messaging.event.StockRejected;
import com.norkadev.resilience.inventory.messaging.event.StockReserved;
import com.norkadev.resilience.inventory.outbox.OutboxService;
import com.norkadev.resilience.inventory.repository.InventoryItemRepository;
import com.norkadev.resilience.inventory.repository.ProcessedEventRepository;
import com.norkadev.resilience.inventory.repository.StockReservationRepository;

@Service
@Transactional(readOnly = true)
public class OrderEventHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderEventHandler.class);

    private final InventoryItemRepository inventoryItemRepository;
    private final StockReservationRepository stockReservationRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final OutboxService outboxService;

    public OrderEventHandler(
            InventoryItemRepository inventoryItemRepository,
            StockReservationRepository stockReservationRepository,
            ProcessedEventRepository processedEventRepository,
            OutboxService outboxService) {
        this.inventoryItemRepository = inventoryItemRepository;
        this.stockReservationRepository = stockReservationRepository;
        this.processedEventRepository = processedEventRepository;
        this.outboxService = outboxService;
    }

    @Transactional
    public void handle(OrderCreated event) {
        if (alreadyProcessed(event.eventId())) {
            return;
        }

        Instant now = Instant.now();
        processedEventRepository.save(new ProcessedEvent(event.eventId(), now));

        if (stockReservationRepository.existsByOrderId(event.orderId())) {
            LOGGER.info("Ignoring OrderCreated for order {} because a reservation already exists", event.orderId());
            return;
        }

        if (!inventoryItemRepository.existsBySku(event.sku())) {
            recordRejected(event, RejectionReason.UNKNOWN_SKU, now);
            LOGGER.info("Rejected stock for order {} (SKU {} unknown)", event.orderId(), event.sku());
            return;
        }

        int updatedRows = inventoryItemRepository.reserveStock(event.sku(), event.quantity(), now);
        if (updatedRows == 0) {
            recordRejected(event, RejectionReason.INSUFFICIENT_STOCK, now);
            LOGGER.info("Rejected stock for order {} (insufficient stock for SKU {})", event.orderId(), event.sku());
            return;
        }

        stockReservationRepository.save(new StockReservation(event.orderId(), event.sku(), event.quantity()));
        outboxService.record(new StockReserved(
                UUID.randomUUID(),
                "StockReserved",
                now,
                event.orderId(),
                event.sku(),
                event.quantity()), RabbitTopology.STOCK_RESERVED_ROUTING_KEY);

        LOGGER.info("Reserved {} units of SKU {} for order {}", event.quantity(), event.sku(), event.orderId());
    }

    @Transactional
    public void handle(OrderCancelled event) {
        if (alreadyProcessed(event.eventId())) {
            return;
        }

        processedEventRepository.save(new ProcessedEvent(event.eventId(), Instant.now()));

        stockReservationRepository.findByOrderId(event.orderId()).ifPresentOrElse(reservation -> {
            if (!reservation.isReserved()) {
                LOGGER.info("Ignoring OrderCancelled for order {} because reservation is already {}",
                        event.orderId(), reservation.getStatus());
                return;
            }
            InventoryItem item = inventoryItemRepository.findBySku(reservation.getSku())
                    .orElseThrow(() -> new IllegalStateException(
                            "Inventory item not found for SKU " + reservation.getSku()));
            item.releaseReservation(reservation.getQuantity());
            reservation.release();
            LOGGER.info("Released {} units of SKU {} for cancelled order {}",
                    reservation.getQuantity(), reservation.getSku(), event.orderId());
        }, () -> LOGGER.info("Ignoring OrderCancelled for order {} because no reservation exists", event.orderId()));
    }

    private void recordRejected(OrderCreated event, RejectionReason reason, Instant now) {
        outboxService.record(new StockRejected(
                UUID.randomUUID(),
                "StockRejected",
                now,
                event.orderId(),
                event.sku(),
                event.quantity(),
                reason), RabbitTopology.STOCK_REJECTED_ROUTING_KEY);
    }

    private boolean alreadyProcessed(UUID eventId) {
        if (processedEventRepository.existsById(eventId)) {
            LOGGER.info("Ignoring duplicate order event {}", eventId);
            return true;
        }
        return false;
    }
}
