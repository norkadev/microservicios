package com.norkadev.resilience.inventory.domain;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "inventory_items")

public class InventoryItem extends BaseEntity {
    @Id
    private UUID id;

    @Column(name = "sku", nullable = false, unique = true, length = 64)
    private String sku;

    @Column(name = "available_quantity", nullable = false)
    private int availableQuantity;

    @Column(name = "reserved_quantity", nullable = false)
    private int reservedQuantity;

    @Version
    @Column(nullable = false)
    private Long version;

    protected InventoryItem() {
    }

    public InventoryItem(String sku, int availableQuantity) {
        if (availableQuantity < 0) {
            throw new IllegalArgumentException("availableQuantity cannot be negative");
        }
        this.id = UUID.randomUUID();
        this.sku = sku;
        this.availableQuantity = availableQuantity;
        this.reservedQuantity = 0;
    }

    public void restock(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Restock quantity must be at least 1");
        }
        this.availableQuantity += quantity;
    }

    public void releaseReservation(int quantity) {
        if (quantity < 1 || this.reservedQuantity < quantity) {
            throw new IllegalStateException(
                    "Cannot release " + quantity + " units for SKU " + sku + " with reserved " + reservedQuantity);
        }
        this.reservedQuantity -= quantity;
        this.availableQuantity += quantity;
    }

    public UUID getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public int getReservedQuantity() {
        return reservedQuantity;
    }

    public Long getVersion() {
        return version;
    }
}