package com.esms.inventory;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('inventory.view')")
    public List<InventoryStockResponse> getAllStock() {
        return inventoryService.getAllStock();
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAuthority('inventory.view')")
    public List<InventoryStockResponse> getLowStock() {
        return inventoryService.getLowStock();
    }

    @PostMapping("/stock-in")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('inventory.adjust')")
    public InventoryMovementResponse stockIn(
            @Valid @RequestBody InventoryStockRequest request) {
        return inventoryService.stockIn(request);
    }

    @PostMapping("/stock-out")
    @PreAuthorize("hasAuthority('inventory.adjust')")
    public InventoryMovementResponse stockOut(
            @Valid @RequestBody InventoryStockRequest request) {
        return inventoryService.stockOut(request);
    }

    @PostMapping("/adjust")
    @PreAuthorize("hasAuthority('inventory.adjust')")
    public InventoryMovementResponse adjust(
            @Valid @RequestBody InventoryAdjustmentRequest request) {
        return inventoryService.adjust(request);
    }

    @GetMapping("/products/{productId}/movements")
    @PreAuthorize("hasAuthority('inventory.view')")
    public List<InventoryMovementResponse> getProductMovements(
            @PathVariable Long productId) {
        return inventoryService.getProductMovements(productId);
    }
}