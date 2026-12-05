package com.norkadev.resilience.inventory.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.norkadev.resilience.inventory.domain.InventoryItem;
import com.norkadev.resilience.inventory.dto.InventoryItemResponse;
import com.norkadev.resilience.inventory.dto.RestockRequest;
import com.norkadev.resilience.inventory.exception.InventoryItemNotFoundException;
import com.norkadev.resilience.inventory.repository.InventoryItemRepository;

@Service
@Transactional(readOnly = true)
public class InventoryService {

    private static final Logger LOGGER = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryItemRepository inventoryItemRepository;

    public InventoryService(InventoryItemRepository inventoryItemRepository) {
        this.inventoryItemRepository = inventoryItemRepository;
    }

    public Page<InventoryItemResponse> findAll(Pageable pageable) {
        Pageable safePageable = pageable;
        if (pageable.getPageSize() > 100) {
            safePageable = PageRequest.of(pageable.getPageNumber(), 100, pageable.getSort());
        }
        return inventoryItemRepository.findAll(safePageable).map(this::toResponse);
    }

    public InventoryItemResponse findBySku(String sku) {
        InventoryItem item = inventoryItemRepository.findBySku(sku)
                .orElseThrow(() -> new InventoryItemNotFoundException(sku));
        return toResponse(item);
    }

    @Transactional
    public InventoryItemResponse restock(String sku, RestockRequest request) {
        InventoryItem item = inventoryItemRepository.findBySku(sku)
                .map(existing -> {
                    existing.restock(request.quantity());
                    return existing;
                })
                .orElseGet(() -> inventoryItemRepository.save(new InventoryItem(sku, request.quantity())));

        LOGGER.info("Restocked {} units for SKU {} (available: {})",
                request.quantity(), sku, item.getAvailableQuantity());
        return toResponse(item);
    }

    private InventoryItemResponse toResponse(InventoryItem item) {
        return new InventoryItemResponse(
                item.getId(),
                item.getSku(),
                item.getAvailableQuantity(),
                item.getReservedQuantity(),
                item.getCreatedAt(),
                item.getUpdatedAt());
    }
}
