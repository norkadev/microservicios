package norkadev.com.catalog_service.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String sku,
        String name,
        String description,
        String category,
        BigDecimal price,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {
}
