package norkadev.com.catalog_service.messaging.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import norkadev.com.catalog_service.domain.ProductEntity;

public record ProductEvent(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        UUID productId,
        String sku,
        String name,
        String description,
        String category,
        BigDecimal price,
        boolean active) implements CatalogEvent {

    public static ProductEvent created(ProductEntity product) {
        return from("ProductCreated", product);
    }

    public static ProductEvent updated(ProductEntity product) {
        return from("ProductUpdated", product);
    }

    private static ProductEvent from(String eventType, ProductEntity product) {
        return new ProductEvent(
                UUID.randomUUID(),
                eventType,
                Instant.now(),
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getCategory(),
                product.getPrice(),
                product.isActive());
    }
}
