package com.norkadev.resilience.inventory.messaging.event;

import java.time.Instant;
import java.util.UUID;

public record ProductEvent(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        UUID productId,
        String sku,
        Boolean active) {
}
