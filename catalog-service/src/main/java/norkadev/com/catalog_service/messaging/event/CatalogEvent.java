package norkadev.com.catalog_service.messaging.event;

import java.time.Instant;
import java.util.UUID;

public sealed interface CatalogEvent permits ProductEvent {

    UUID eventId();

    String eventType();

    Instant occurredAt();

    UUID productId();
}
