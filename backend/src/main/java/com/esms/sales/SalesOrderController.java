package com.esms.sales;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sales")
public class SalesOrderController {

    private final SalesOrderService salesOrderService;

    public SalesOrderController(SalesOrderService salesOrderService) {
        this.salesOrderService = salesOrderService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('sales.create')")
    public ResponseEntity<SalesOrderResponse> create(
            @Valid @RequestBody SalesOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(salesOrderService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('sales.view')")
    public ResponseEntity<List<SalesOrderResponse>> getAll() {
        return ResponseEntity.ok(salesOrderService.getAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('sales.view')")
    public ResponseEntity<SalesOrderResponse> getById(
            @PathVariable Long id) {
        return ResponseEntity.ok(salesOrderService.getById(id));
    }

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasAuthority('sales.view')")
    public ResponseEntity<List<SalesOrderResponse>> getByCustomer(
            @PathVariable Long customerId) {
        return ResponseEntity.ok(
                salesOrderService.getByCustomer(customerId));
    }

    @PatchMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('sales.update')")
    public ResponseEntity<SalesOrderResponse> confirm(
            @PathVariable Long id) {
        return ResponseEntity.ok(salesOrderService.confirm(id));
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('sales.update')")
    public ResponseEntity<SalesOrderResponse> complete(
            @PathVariable Long id) {
        return ResponseEntity.ok(salesOrderService.complete(id));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('sales.cancel')")
    public ResponseEntity<SalesOrderResponse> cancel(
            @PathVariable Long id) {
        return ResponseEntity.ok(salesOrderService.cancel(id));
    }
}