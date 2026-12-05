package com.norkadev.resilience.inventory.service;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.norkadev.resilience.inventory.domain.InventoryItem;
import com.norkadev.resilience.inventory.domain.ProcessedEvent;
import com.norkadev.resilience.inventory.messaging.event.ProductEvent;
import com.norkadev.resilience.inventory.repository.InventoryItemRepository;
import com.norkadev.resilience.inventory.repository.ProcessedEventRepository;

@Service
@Transactional(readOnly = true)
public class CatalogEventHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(CatalogEventHandler.class);

    private final InventoryItemRepository inventoryItemRepository;
    private final ProcessedEventRepository processedEventRepository;

    public CatalogEventHandler(
            InventoryItemRepository inventoryItemRepository,
            ProcessedEventRepository processedEventRepository) {
        this.inventoryItemRepository = inventoryItemRepository;
        this.processedEventRepository = processedEventRepository;
    }

    @Transactional
    public void handleCreated(ProductEvent event) {
        if (alreadyProcessed(event.eventId())) {
            return;
        }

        processedEventRepository.save(new ProcessedEvent(event.eventId(), Instant.now()));

        if (inventoryItemRepository.existsBySku(event.sku())) {
            LOGGER.info("SKU {} already exists in inventory; skipping initialization", event.sku());
            return;
        }

        inventoryItemRepository.save(new InventoryItem(event.sku(), 0));
        LOGGER.info("Initialized inventory item for SKU {} with 0 available units", event.sku());
    }

    @Transactional
    public void handleUpdated(ProductEvent event) {
        if (alreadyProcessed(event.eventId())) {
            return;
        }

        processedEventRepository.save(new ProcessedEvent(event.eventId(), Instant.now()));
        LOGGER.info("Acknowledged ProductUpdated event {} for SKU {}", event.eventId(), event.sku());
    }

    private boolean alreadyProcessed(UUID eventId) {
        if (processedEventRepository.existsById(eventId)) {
            LOGGER.info("Ignoring duplicate catalog event {}", eventId);
            return true;
        }
        return false;
    }
}
