package com.norkadev.resilience.inventory.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.norkadev.resilience.inventory.dto.InventoryItemResponse;
import com.norkadev.resilience.inventory.dto.RestockRequest;
import com.norkadev.resilience.inventory.service.InventoryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/inventory")
@Validated
@Tag(name = "Inventory", description = "Consulta y abastecimiento de stock")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    @Operation(summary = "Listar inventario paginado")
    @ApiResponse(responseCode = "200", description = "Listado paginado de ítems")
    public ResponseEntity<Page<InventoryItemResponse>> findAll(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(inventoryService.findAll(pageable));
    }

    @GetMapping("/{sku}")
    @Operation(summary = "Consultar stock por SKU")
    @ApiResponse(responseCode = "200", description = "Ítem encontrado")
    @ApiResponse(responseCode = "404", description = "SKU no encontrado")
    public ResponseEntity<InventoryItemResponse> findBySku(@PathVariable @NotBlank @Size(max = 64) String sku) {
        return ResponseEntity.ok(inventoryService.findBySku(sku));
    }

    @PostMapping("/{sku}/restock")
    @Operation(summary = "Reabastecer o registrar stock para un SKU")
    @ApiResponse(responseCode = "200", description = "Stock actualizado")
    @ApiResponse(responseCode = "400", description = "Solicitud inválida")
    @ApiResponse(responseCode = "409", description = "Conflicto de concurrencia")

    public ResponseEntity<InventoryItemResponse> restock(
            @PathVariable @NotBlank @Size(max = 64) String sku,
            @RequestBody @Valid RestockRequest request) {
        return ResponseEntity.ok(inventoryService.restock(sku, request));
    }
}