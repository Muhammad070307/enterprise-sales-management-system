package com.esms.purchases;

import com.esms.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/purchases")
public class PurchaseController {

    private final PurchaseOrderService purchaseOrderService;

    public PurchaseController(PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderService = purchaseOrderService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('purchases.create')")
    public ApiResponse<PurchaseOrderResponse> createPurchaseOrder(
            @Valid @RequestBody PurchaseOrderRequest request
    ) {
        return ApiResponse.success(
                "Purchase order created successfully.",
                purchaseOrderService.createPurchaseOrder(request)
        );
    }

    @GetMapping
    @PreAuthorize("hasAuthority('purchases.view')")
    public ApiResponse<List<PurchaseOrderResponse>> getAllPurchaseOrders() {
        return ApiResponse.success(
                "Purchase orders retrieved successfully.",
                purchaseOrderService.getAllPurchaseOrders()
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('purchases.view')")
    public ApiResponse<PurchaseOrderResponse> getPurchaseOrderById(
            @PathVariable Long id
    ) {
        return ApiResponse.success(
                "Purchase order retrieved successfully.",
                purchaseOrderService.getPurchaseOrderById(id)
        );
    }

    @GetMapping("/number/{orderNumber}")
    @PreAuthorize("hasAuthority('purchases.view')")
    public ApiResponse<PurchaseOrderResponse> getPurchaseOrderByNumber(
            @PathVariable String orderNumber
    ) {
        return ApiResponse.success(
                "Purchase order retrieved successfully.",
                purchaseOrderService.getPurchaseOrderByNumber(orderNumber)
        );
    }

    @PatchMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('purchases.submit')")
    public ApiResponse<PurchaseOrderResponse> submitForApproval(
            @PathVariable Long id
    ) {
        return ApiResponse.success(
                "Purchase order submitted for approval.",
                purchaseOrderService.submitForApproval(id)
        );
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('purchases.approve')")
    public ApiResponse<PurchaseOrderResponse> approvePurchaseOrder(
            @PathVariable Long id
    ) {
        return ApiResponse.success(
                "Purchase order approved successfully.",
                purchaseOrderService.approvePurchaseOrder(id)
        );
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('purchases.approve')")
    public ApiResponse<PurchaseOrderResponse> rejectPurchaseOrder(
            @PathVariable Long id
    ) {
        return ApiResponse.success(
                "Purchase order rejected.",
                purchaseOrderService.rejectPurchaseOrder(id)
        );
    }

    @PostMapping("/{id}/receive")
    @PreAuthorize("hasAuthority('purchases.receive')")
    public ApiResponse<PurchaseOrderResponse> receiveGoods(
            @PathVariable Long id,
            @Valid @RequestBody PurchaseReceiptRequest request
    ) {
        return ApiResponse.success(
                "Purchase order goods received successfully.",
                purchaseOrderService.receiveGoods(id, request)
        );
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('purchases.cancel')")
    public ApiResponse<PurchaseOrderResponse> cancelPurchaseOrder(
            @PathVariable Long id
    ) {
        return ApiResponse.success(
                "Purchase order cancelled successfully.",
                purchaseOrderService.cancelPurchaseOrder(id)
        );
    }
}
