package com.norkadev.resilience.inventory.exception;

public class InventoryItemNotFoundException extends RuntimeException {

    public InventoryItemNotFoundException(String sku) {
        super("Inventory item not found for SKU: " + sku);
    }

}
