package com.esms.purchases;

import com.esms.inventory.InventoryService;
import com.esms.inventory.InventoryStockRequest;
import com.esms.products.Product;
import com.esms.products.ProductRepository;
import com.esms.suppliers.Supplier;
import com.esms.suppliers.SupplierRepository;
import com.esms.common.exception.ResourceNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final InventoryService inventoryService;

    public PurchaseOrderService(
            PurchaseOrderRepository purchaseOrderRepository,
            SupplierRepository supplierRepository,
            ProductRepository productRepository,
            InventoryService inventoryService
    ) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
        this.inventoryService = inventoryService;
    }

    public PurchaseOrderResponse createPurchaseOrder(
            PurchaseOrderRequest request
    ) {
        Supplier supplier = supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Supplier not found with ID: " + request.supplierId()
                ));

        if (!supplier.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot create a purchase order for an inactive supplier."
            );
        }

        PurchaseOrder order = new PurchaseOrder();
        order.setOrderNumber(generateOrderNumber());
        order.setSupplier(supplier);
        order.setStatus(PurchaseOrderStatus.DRAFT);
        order.setNotes(request.notes());
        order.setCreatedBy(currentUsername());

        BigDecimal total = BigDecimal.ZERO;
        Set<Long> productIds = new HashSet<>();

        for (PurchaseOrderItemRequest itemRequest : request.items()) {

            if (!productIds.add(itemRequest.productId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A product cannot appear more than once in a purchase order."
                );
            }

            Product product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product not found with ID: " + itemRequest.productId()
                    ));

            if (!product.isActive()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Inactive products cannot be added to purchase orders."
                );
            }

            BigDecimal lineTotal = itemRequest.unitCost()
                    .multiply(BigDecimal.valueOf(itemRequest.quantity()));

            PurchaseOrderItem item = new PurchaseOrderItem();
            item.setProduct(product);
            item.setQuantity(itemRequest.quantity());
            item.setReceivedQuantity(0);
            item.setUnitCost(itemRequest.unitCost());
            item.setLineTotal(lineTotal);

            order.addItem(item);
            total = total.add(lineTotal);
        }

        order.setTotalAmount(total);

        return toResponse(purchaseOrderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderResponse> getAllPurchaseOrders() {
        return purchaseOrderRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse getPurchaseOrderById(Long id) {
        return toResponse(findOrder(id));
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse getPurchaseOrderByNumber(String orderNumber) {
        PurchaseOrder order = purchaseOrderRepository
                .findByOrderNumberIgnoreCase(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Purchase order not found: " + orderNumber
                ));

        return toResponse(order);
    }

    public PurchaseOrderResponse submitForApproval(Long id) {
        PurchaseOrder order = findOrderForUpdate(id);

        requireStatus(
                order,
                PurchaseOrderStatus.DRAFT,
                "Only draft purchase orders can be submitted."
        );

        order.setStatus(PurchaseOrderStatus.PENDING_APPROVAL);

        return toResponse(order);
    }

    public PurchaseOrderResponse approvePurchaseOrder(Long id) {
        PurchaseOrder order = findOrderForUpdate(id);

        requireStatus(
                order,
                PurchaseOrderStatus.PENDING_APPROVAL,
                "Only pending purchase orders can be approved."
        );

        order.setStatus(PurchaseOrderStatus.APPROVED);
        order.setApprovedBy(currentUsername());
        order.setApprovedAt(LocalDateTime.now());

        return toResponse(order);
    }

    public PurchaseOrderResponse rejectPurchaseOrder(Long id) {
        PurchaseOrder order = findOrderForUpdate(id);

        requireStatus(
                order,
                PurchaseOrderStatus.PENDING_APPROVAL,
                "Only pending purchase orders can be rejected."
        );

        order.setStatus(PurchaseOrderStatus.REJECTED);

        return toResponse(order);
    }

    public PurchaseOrderResponse receiveGoods(
            Long id,
            PurchaseReceiptRequest request
    ) {
        PurchaseOrder order = findOrderForUpdate(id);

        if (order.getStatus() != PurchaseOrderStatus.APPROVED
                && order.getStatus() != PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only approved or partially received orders can receive goods."
            );
        }

        Set<Long> receivedItemIds = new HashSet<>();

        for (PurchaseReceiptItemRequest receipt : request.items()) {

            if (!receivedItemIds.add(receipt.purchaseOrderItemId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A purchase order item cannot appear more than once in a receipt."
                );
            }

            PurchaseOrderItem orderItem = order.getItems()
                    .stream()
                    .filter(item -> item.getId().equals(
                            receipt.purchaseOrderItemId()
                    ))
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "The selected item does not belong to this purchase order."
                    ));

            int remaining = orderItem.getQuantity()
                    - orderItem.getReceivedQuantity();

            if (receipt.quantity() > remaining) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Receipt quantity exceeds the outstanding quantity for product: "
                                + orderItem.getProduct().getName()
                );
            }

            inventoryService.stockIn(
                    new InventoryStockRequest(
                            orderItem.getProduct().getId(),
                            receipt.quantity(),
                            "Purchase order receipt: " + order.getOrderNumber(),
                            order.getOrderNumber()
                    )
            );

            orderItem.setReceivedQuantity(
                    orderItem.getReceivedQuantity() + receipt.quantity()
            );
        }

        boolean fullyReceived = order.getItems()
                .stream()
                .allMatch(item ->
                        item.getReceivedQuantity().equals(item.getQuantity())
                );

        order.setStatus(
                fullyReceived
                        ? PurchaseOrderStatus.RECEIVED
                        : PurchaseOrderStatus.PARTIALLY_RECEIVED
        );

        return toResponse(order);
    }

    public PurchaseOrderResponse cancelPurchaseOrder(Long id) {
        PurchaseOrder order = findOrderForUpdate(id);

        boolean cancellable =
                order.getStatus() == PurchaseOrderStatus.DRAFT
                || order.getStatus() == PurchaseOrderStatus.PENDING_APPROVAL
                || (order.getStatus() == PurchaseOrderStatus.APPROVED
                    && order.getItems().stream()
                    .allMatch(item -> item.getReceivedQuantity() == 0));

        if (!cancellable) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This purchase order cannot be cancelled in its current status."
            );
        }

        order.setStatus(PurchaseOrderStatus.CANCELLED);

        return toResponse(order);
    }

    private PurchaseOrder findOrder(Long id) {
        return purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Purchase order not found with ID: " + id
                ));
    }

    private PurchaseOrder findOrderForUpdate(Long id) {
        return purchaseOrderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Purchase order not found with ID: " + id
                ));
    }

    private void requireStatus(
            PurchaseOrder order,
            PurchaseOrderStatus expected,
            String message
    ) {
        if (order.getStatus() != expected) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    message
            );
        }
    }

    private String generateOrderNumber() {
        String orderNumber;

        do {
            orderNumber = "PO-" + UUID.randomUUID()
                    .toString()
                    .substring(0, 12)
                    .toUpperCase();
        } while (purchaseOrderRepository.existsByOrderNumber(orderNumber));

        return orderNumber;
    }

    private String currentUsername() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return "SYSTEM";
        }

        return authentication.getName();
    }

    private PurchaseOrderResponse toResponse(PurchaseOrder order) {

        List<PurchaseOrderItemResponse> items = order.getItems()
                .stream()
                .map(item -> new PurchaseOrderItemResponse(
                        item.getId(),
                        item.getProduct().getId(),
                        item.getProduct().getSku(),
                        item.getProduct().getName(),
                        item.getQuantity(),
                        item.getReceivedQuantity(),
                        item.getQuantity() - item.getReceivedQuantity(),
                        item.getUnitCost(),
                        item.getLineTotal()
                ))
                .toList();

        return new PurchaseOrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getSupplier().getId(),
                order.getSupplier().getSupplierCode(),
                order.getSupplier().getSupplierName(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getNotes(),
                order.getCreatedBy(),
                order.getApprovedBy(),
                order.getApprovedAt(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                items
        );
    }
}
