package com.norkadev.resilience.inventory.messaging.config;

public final class RabbitTopology {

    // Exchanges
    public static final String ORDERS_EVENTS_EXCHANGE = "orders.exchange";
    public static final String INVENTORY_EVENTS_EXCHANGE = "inventory.exchange";
    public static final String CATALOG_EVENTS_EXCHANGE = "catalog.exchange";
    // cola de order-service para inventory-service y su dead-letter
    public static final String ORDER_EVENTS_QUEUE = "inventory-service.order-queue";
    public static final String ORDER_EVENTS_DLX = ORDER_EVENTS_QUEUE + ".dlx";
    public static final String ORDER_EVENTS_DLQ = ORDER_EVENTS_QUEUE + ".dlq";
    // Cola de inventory-service para catálogo y su dead-letter
    public static final String CATALOG_EVENTS_QUEUE = "inventory-service.catalog-queue";
    public static final String CATALOG_EVENTS_DLX = CATALOG_EVENTS_QUEUE + ".dlx";
    public static final String CATALOG_EVENTS_DLQ = CATALOG_EVENTS_QUEUE + ".dlq";

    // Routing keys: <agregado>.<evento>.rtk (siempre tres palabras)
    public static final String ORDER_CREATED_ROUTING_KEY = "order.created.rtk";
    public static final String ORDER_CANCELLED_ROUTING_KEY = "order.cancelled.rtk";
    public static final String STOCK_RESERVED_ROUTING_KEY = "stock.reserved.rtk";
    public static final String STOCK_REJECTED_ROUTING_KEY = "stock.rejected.rtk";

    // Routing keys y binding de catálogo
    public static final String PRODUCT_CREATED_ROUTING_KEY = "product.created.rtk";
    public static final String PRODUCT_UPDATED_ROUTING_KEY = "product.updated.rtk";
    public static final String CATALOG_EVENTS_BINDING_KEY = "product.*.rtk";

    // Patrón de binding de la cola de order-service: '*' sustituye exactamente una
    // palabra
    public static final String ORDER_EVENTS_BINDING_KEY = "order.*.rtk";

    private RabbitTopology() {
    }
}