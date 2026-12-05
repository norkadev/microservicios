package norkadev.com.catalog_service.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import norkadev.com.catalog_service.dto.CreateProductRequest;
import norkadev.com.catalog_service.repository.ProductRepository;
import norkadev.com.catalog_service.service.ProductService;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
public class CatalogDataSeeder implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(CatalogDataSeeder.class);

    private final ProductRepository productRepository;
    private final ProductService productService;
    private final SeedProperties seedProperties;
    private final ResourcePatternResolver resourceResolver;
    private final JsonMapper jsonMapper;

    public CatalogDataSeeder(
            ProductRepository productRepository,
            ProductService productService,
            SeedProperties seedProperties,
            ResourcePatternResolver resourceResolver,
            JsonMapper jsonMapper) {
        this.productRepository = productRepository;
        this.productService = productService;
        this.seedProperties = seedProperties;
        this.resourceResolver = resourceResolver;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!seedProperties.enabled()) {
            LOGGER.info("Catalog data seeding is disabled");
            return;
        }
        if (productRepository.count() > 0) {
            LOGGER.info("Catalog already contains products; skipping seed");
            return;
        }

        try {
            Resource[] resources = resourceResolver.getResources(seedProperties.locationPattern());
            Arrays.sort(resources, Comparator.comparing(r -> r.getFilename() != null ? r.getFilename() : ""));

            if (resources.length == 0) {
                LOGGER.warn("No seed files found matching pattern: {}", seedProperties.locationPattern());
                return;
            }

            int totalLoaded = 0;
            for (Resource resource : resources) {
                totalLoaded += loadFile(resource);
            }
            LOGGER.info("Finished seeding {} products from {} file(s)", totalLoaded, resources.length);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read catalog seed files", exception);
        }
    }

    private int loadFile(Resource resource) throws IOException {
        try (InputStream inputStream = resource.getInputStream()) {
            List<CreateProductRequest> products = jsonMapper.readValue(
                    inputStream,
                    new TypeReference<List<CreateProductRequest>>() {
                    });

            for (CreateProductRequest request : products) {
                if (!productRepository.existsBySku(request.sku())) {
                    productService.create(request);
                }
            }
            LOGGER.info("Loaded {} products from seed file {}", products.size(), resource.getFilename());
            return products.size();
        }
    }
}
