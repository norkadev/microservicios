package com.norkadev.resilience.inventory.messaging.event;

import java.time.Instant;
import java.util.UUID;

public record OrderCancelled(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        UUID orderId,
        String sku,
        Integer quantity) {
}
