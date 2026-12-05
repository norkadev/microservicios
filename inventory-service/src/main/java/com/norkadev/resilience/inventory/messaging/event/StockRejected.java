package com.norkadev.resilience.inventory.messaging.event;

import java.time.Instant;
import java.util.UUID;

import com.norkadev.resilience.inventory.domain.RejectionReason;

public record StockRejected(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        UUID orderId,
        String sku,
        int quantity,
        RejectionReason reason) implements InventoryEvent {
}
