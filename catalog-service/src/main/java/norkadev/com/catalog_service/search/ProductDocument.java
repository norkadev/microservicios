package norkadev.com.catalog_service.search;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.DateFormat;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import norkadev.com.catalog_service.messaging.event.ProductEvent;

@Document(indexName = "products")
public class ProductDocument {

    @Id
    @Field(type = FieldType.Keyword)
    private String sku;

    @Field(type = FieldType.Text)
    private String name;

    @Field(type = FieldType.Text)
    private String description;

    @Field(type = FieldType.Keyword)
    private String category;

    @Field(type = FieldType.Double)
    private BigDecimal price;

    @Field(type = FieldType.Boolean)
    private boolean active;

    @Field(type = FieldType.Date, format = DateFormat.date_time)
    private Instant updatedAt;

    protected ProductDocument() {
    }

    public ProductDocument(
            String sku,
            String name,
            String description,
            String category,
            BigDecimal price,
            boolean active,
            Instant updatedAt) {
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.category = category;
        this.price = price;
        this.active = active;
        this.updatedAt = updatedAt;
    }

    public static ProductDocument fromEvent(ProductEvent event) {
        return new ProductDocument(
                event.sku(),
                event.name(),
                event.description(),
                event.category(),
                event.price(),
                event.active(),
                event.occurredAt());
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
