package com.norkadev.resilience.inventory.dto;

import java.time.Instant;
import java.util.UUID;

public record InventoryItemResponse(
        UUID id,
        String sku,
        int availableQuantity,
        int reservedQuantity,
        Instant createdAt,
        Instant updatedAt) {
}
