package norkadev.com.catalog_service.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import norkadev.com.catalog_service.domain.ProductEntity;
import norkadev.com.catalog_service.dto.CreateProductRequest;
import norkadev.com.catalog_service.dto.ProductResponse;
import norkadev.com.catalog_service.dto.UpdateProductRequest;
import norkadev.com.catalog_service.exception.DuplicateSkuException;
import norkadev.com.catalog_service.exception.ProductNotFoundException;
import norkadev.com.catalog_service.messaging.config.RabbitTopology;
import norkadev.com.catalog_service.messaging.event.ProductEvent;
import norkadev.com.catalog_service.outbox.OutboxService;
import norkadev.com.catalog_service.repository.ProductRepository;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;
    private final OutboxService outboxService;

    public ProductService(ProductRepository productRepository, OutboxService outboxService) {
        this.productRepository = productRepository;
        this.outboxService = outboxService;
    }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        if (productRepository.existsBySku(request.sku())) {
            throw new DuplicateSkuException(request.sku());
        }

        ProductEntity product = productRepository.saveAndFlush(new ProductEntity(
                request.sku(),
                request.name(),
                request.description(),
                request.category(),
                request.price()));

        outboxService.record(ProductEvent.created(product), RabbitTopology.PRODUCT_CREATED_ROUTING_KEY);

        LOGGER.info("Created product {} with SKU {}", product.getId(), product.getSku());
        return toResponse(product);
    }

    @Transactional
    public ProductResponse update(String sku, UpdateProductRequest request) {
        ProductEntity product = productRepository.findBySku(sku)
                .orElseThrow(() -> new ProductNotFoundException(sku));

        product.update(
                request.name(),
                request.description(),
                request.category(),
                request.price(),
                request.active());

        ProductEntity saved = productRepository.saveAndFlush(product);

        outboxService.record(ProductEvent.updated(saved), RabbitTopology.PRODUCT_UPDATED_ROUTING_KEY);

        LOGGER.info("Updated product {} with SKU {}", saved.getId(), saved.getSku());
        return toResponse(saved);
    }

    public ProductResponse findBySku(String sku) {
        ProductEntity product = productRepository.findBySku(sku)
                .orElseThrow(() -> new ProductNotFoundException(sku));
        return toResponse(product);
    }

    public Page<ProductResponse> findAll(Pageable pageable) {
        Pageable safePageable = pageable;
        if (pageable.getPageSize() > 100) {
            safePageable = PageRequest.of(pageable.getPageNumber(), 100, pageable.getSort());
        }
        return productRepository.findAll(safePageable).map(this::toResponse);
    }

    private ProductResponse toResponse(ProductEntity product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getCategory(),
                product.getPrice(),
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt());
    }
}
