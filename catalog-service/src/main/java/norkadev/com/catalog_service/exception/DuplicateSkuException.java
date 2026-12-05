package norkadev.com.catalog_service.exception;

public class DuplicateSkuException extends RuntimeException {

    public DuplicateSkuException(String sku) {
        super("Product already exists for SKU: " + sku);
    }
}
