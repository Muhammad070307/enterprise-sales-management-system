
package com.esms.sales;

import com.esms.customers.Customer;
import com.esms.customers.CustomerRepository;
import com.esms.inventory.InventoryService;
import com.esms.inventory.InventoryStockRequest;
import com.esms.products.Product;
import com.esms.products.ProductRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class SalesOrderService {

    private final SalesOrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final InventoryService inventoryService;

    public SalesOrderService(
            SalesOrderRepository orderRepository,
            CustomerRepository customerRepository,
            ProductRepository productRepository,
            InventoryService inventoryService) {

        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.inventoryService = inventoryService;
    }

    @Transactional
    public SalesOrderResponse create(SalesOrderRequest request) {

        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));

        SalesOrder order = new SalesOrder();
        order.setOrderNumber(generateOrderNumber());
        order.setCustomer(customer);
        order.setStatus(SalesOrderStatus.DRAFT);
        order.setNotes(request.notes());

        BigDecimal subtotal = BigDecimal.ZERO;

        for (SalesOrderItemRequest itemRequest : request.items()) {

            Product product = productRepository.findById(
                    itemRequest.productId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Product not found: " + itemRequest.productId()));

            if (!Boolean.TRUE.equals(product.isActive())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Product is inactive: " + product.getName());
            }

            BigDecimal unitPrice = money(product.getSellingPrice());

            BigDecimal lineTotal = unitPrice.multiply(
                    BigDecimal.valueOf(itemRequest.quantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            SalesOrderItem item = new SalesOrderItem();
            item.setProduct(product);
            item.setProductSku(product.getSku());
            item.setProductName(product.getName());
            item.setUnitPrice(unitPrice);
            item.setQuantity(itemRequest.quantity());
            item.setLineTotal(lineTotal);

            order.addItem(item);
            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal discount = money(
                request.discountAmount() == null
                        ? BigDecimal.ZERO : request.discountAmount());

        BigDecimal taxRate = request.taxRate() == null
                ? BigDecimal.ZERO : request.taxRate();

        if (discount.compareTo(subtotal) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Discount cannot exceed the order subtotal");
        }

        BigDecimal taxableAmount = subtotal.subtract(discount);

        BigDecimal taxAmount = taxableAmount
                .multiply(taxRate)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

        BigDecimal total = taxableAmount.add(taxAmount);

        order.setSubtotal(money(subtotal));
        order.setDiscountAmount(discount);
        order.setTaxRate(taxRate);
        order.setTaxAmount(money(taxAmount));
        order.setTotalAmount(money(total));

        SalesOrder saved = orderRepository.save(order);

        return toResponse(saved);
    }

    @Transactional
    public SalesOrderResponse getById(Long id) {
        return toResponse(findOrder(id));
    }

    @Transactional
    public List<SalesOrderResponse> getAll() {

        return orderRepository.findAll(
                        Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<SalesOrderResponse> getByCustomer(Long customerId) {

        if (!customerRepository.existsById(customerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Customer not found");
        }

        return orderRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Confirm order and deduct inventory in one transaction.
    @Transactional
    public SalesOrderResponse confirm(Long id) {

        SalesOrder order = findOrderForUpdate(id);

        if (order.getStatus() != SalesOrderStatus.DRAFT) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only draft orders can be confirmed");
        }

        // Consistent product lock ordering helps reduce deadlocks.
        List<SalesOrderItem> items = order.getItems()
                .stream()
                .sorted(Comparator.comparing(
                        item -> item.getProduct().getId()))
                .toList();

        for (SalesOrderItem item : items) {

            Product product = item.getProduct();

            if (!Boolean.TRUE.equals(product.isActive())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Product is inactive: " + item.getProductName());
            }

            inventoryService.stockOut(
                    new InventoryStockRequest(
                            product.getId(),
                            item.getQuantity(),
                            "Sales order confirmation: "
                                    + order.getOrderNumber(),
                            order.getOrderNumber()
                    )
            );
        }

        order.setStatus(SalesOrderStatus.CONFIRMED);

        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public SalesOrderResponse complete(Long id) {

        SalesOrder order = findOrder(id);

        if (order.getStatus() != SalesOrderStatus.CONFIRMED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only confirmed orders can be completed");
        }

        order.setStatus(SalesOrderStatus.COMPLETED);

        return toResponse(orderRepository.save(order));
    }

    // Restore inventory when a confirmed order is cancelled.
    @Transactional
    public SalesOrderResponse cancel(Long id) {

        SalesOrder order = findOrderForUpdate(id);

        if (order.getStatus() == SalesOrderStatus.COMPLETED
                || order.getStatus() == SalesOrderStatus.CANCELLED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Completed or already cancelled orders cannot be cancelled");
        }

        if (order.getStatus() == SalesOrderStatus.CONFIRMED) {

            List<SalesOrderItem> items = order.getItems()
                    .stream()
                    .sorted(Comparator.comparing(
                            item -> item.getProduct().getId()))
                    .toList();

            for (SalesOrderItem item : items) {

                Product product = item.getProduct();

                inventoryService.stockIn(
                        new InventoryStockRequest(
                                product.getId(),
                                item.getQuantity(),
                                "Sales order cancellation: "
                                        + order.getOrderNumber(),
                                order.getOrderNumber() + "-CANCEL"
                        )
                );
            }
        }

        order.setStatus(SalesOrderStatus.CANCELLED);

        return toResponse(orderRepository.save(order));
    }

    private SalesOrder findOrder(Long id) {

        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sales order not found"));
    }

    private SalesOrder findOrderForUpdate(Long id) {

        return orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sales order not found"));
    }

    private String generateOrderNumber() {

        return "SO-" + System.currentTimeMillis() + "-"
                + UUID.randomUUID().toString()
                .substring(0, 6).toUpperCase();
    }

    private BigDecimal money(BigDecimal value) {

        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private SalesOrderResponse toResponse(SalesOrder order) {

        List<SalesOrderItemResponse> items = order.getItems()
                .stream()
                .map(item -> new SalesOrderItemResponse(
                        item.getId(),
                        item.getProduct().getId(),
                        item.getProductSku(),
                        item.getProductName(),
                        item.getUnitPrice(),
                        item.getQuantity(),
                        item.getLineTotal()))
                .toList();

        return new SalesOrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomer().getId(),
                order.getCustomer().getFullName(),
                order.getStatus(),
                order.getSubtotal(),
                order.getDiscountAmount(),
                order.getTaxRate(),
                order.getTaxAmount(),
                order.getTotalAmount(),
                order.getNotes(),
                items,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
