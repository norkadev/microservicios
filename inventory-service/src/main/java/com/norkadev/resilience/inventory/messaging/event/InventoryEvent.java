package com.norkadev.resilience.inventory.messaging.event;

import java.time.Instant;
import java.util.UUID;

public sealed interface InventoryEvent permits StockReserved, StockRejected {

    UUID eventId();

    String eventType();

    Instant occurredAt();

    UUID orderId();
}
