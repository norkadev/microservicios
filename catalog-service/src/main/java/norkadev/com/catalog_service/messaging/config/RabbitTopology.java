package norkadev.com.catalog_service.messaging.config;

public final class RabbitTopology {

    // Exchange de catálogo
    public static final String CATALOG_EVENTS_EXCHANGE = "catalog.exchange";

    // Cola de indexación de catalog-service y su dead-letter
    public static final String CATALOG_EVENTS_QUEUE = "catalog-service.indexer-queue";
    public static final String CATALOG_EVENTS_DLX = CATALOG_EVENTS_QUEUE + ".dlx";
    public static final String CATALOG_EVENTS_DLQ = CATALOG_EVENTS_QUEUE + ".dlq";

    // Routing keys y binding: <agregado>.<evento>.rtk
    public static final String PRODUCT_CREATED_ROUTING_KEY = "product.created.rtk";
    public static final String PRODUCT_UPDATED_ROUTING_KEY = "product.updated.rtk";
    public static final String CATALOG_EVENTS_BINDING_KEY = "product.*.rtk";

    private RabbitTopology() {
    }
}
