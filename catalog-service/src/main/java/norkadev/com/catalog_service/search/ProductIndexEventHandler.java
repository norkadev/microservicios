package norkadev.com.catalog_service.search;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import norkadev.com.catalog_service.domain.ProcessedEvent;
import norkadev.com.catalog_service.messaging.event.ProductEvent;
import norkadev.com.catalog_service.repository.ProcessedEventRepository;

@Service
@Transactional(readOnly = true)
public class ProductIndexEventHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProductIndexEventHandler.class);

    private final ProductSearchRepository productSearchRepository;
    private final ProcessedEventRepository processedEventRepository;

    public ProductIndexEventHandler(
            ProductSearchRepository productSearchRepository,
            ProcessedEventRepository processedEventRepository) {
        this.productSearchRepository = productSearchRepository;
        this.processedEventRepository = processedEventRepository;
    }

    @Transactional
    public void handle(ProductEvent event) {
        if (alreadyProcessed(event.eventId())) {
            return;
        }

        processedEventRepository.save(new ProcessedEvent(event.eventId(), Instant.now()));
        productSearchRepository.save(ProductDocument.fromEvent(event));

        LOGGER.info("Indexed product {} (SKU {}) in Elasticsearch from {}",
                event.productId(), event.sku(), event.eventType());
    }

    private boolean alreadyProcessed(UUID eventId) {
        if (processedEventRepository.existsById(eventId)) {
            LOGGER.info("Ignoring duplicate catalog index event {}", eventId);
            return true;
        }
        return false;
    }
}
