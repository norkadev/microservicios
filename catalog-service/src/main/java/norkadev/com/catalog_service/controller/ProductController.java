package norkadev.com.catalog_service.controller;

import java.math.BigDecimal;
import java.net.URI;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import norkadev.com.catalog_service.dto.CreateProductRequest;
import norkadev.com.catalog_service.dto.ProductResponse;
import norkadev.com.catalog_service.dto.UpdateProductRequest;
import norkadev.com.catalog_service.search.ProductDocument;
import norkadev.com.catalog_service.search.ProductSearchService;
import norkadev.com.catalog_service.service.ProductService;

@RestController
@RequestMapping("/api/products")
@Validated
@Tag(name = "Products", description = "Gestión transaccional del catálogo de productos")
public class ProductController {

    private final ProductService productService;
    private final ProductSearchService productSearchService;

    public ProductController(ProductService productService, ProductSearchService productSearchService) {
        this.productService = productService;
        this.productSearchService = productSearchService;
    }

    @PostMapping
    @Operation(summary = "Crear un nuevo producto")
    @ApiResponse(responseCode = "201", description = "Producto creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "409", description = "El SKU ya existe")
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        ProductResponse created = productService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{sku}")
                .buildAndExpand(created.sku())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{sku}")
    @Operation(summary = "Actualizar un producto existente")
    @ApiResponse(responseCode = "200", description = "Producto actualizado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    @ApiResponse(responseCode = "409", description = "Conflicto de concurrencia")
    public ResponseEntity<ProductResponse> update(
            @PathVariable @NotBlank @Size(max = 64) String sku,
            @Valid @RequestBody UpdateProductRequest request) {
        return ResponseEntity.ok(productService.update(sku, request));
    }

    @GetMapping("/{sku}")
    @Operation(summary = "Consultar producto por SKU")
    @ApiResponse(responseCode = "200", description = "Producto encontrado")
    @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    public ResponseEntity<ProductResponse> findBySku(@PathVariable @NotBlank @Size(max = 64) String sku) {
        return ResponseEntity.ok(productService.findBySku(sku));
    }

    @GetMapping
    @Operation(summary = "Listar productos paginados desde base transaccional")
    @ApiResponse(responseCode = "200", description = "Listado paginado")
    public ResponseEntity<Page<ProductResponse>> findAll(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(productService.findAll(pageable));
    }

    @GetMapping("/search")
    @Operation(summary = "Buscar productos en Elasticsearch con filtros y tolerancia a errores tipográficos")
    @ApiResponse(responseCode = "200", description = "Resultados de búsqueda paginados")
    public ResponseEntity<Page<ProductDocument>> search(
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(productSearchService.search(query, category, minPrice, maxPrice, pageable));
    }

}
