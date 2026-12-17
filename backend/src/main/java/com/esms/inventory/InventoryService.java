
package com.esms.inventory;

import com.esms.products.Product;
import com.esms.products.ProductRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class InventoryService {

    private final ProductRepository productRepository;
    private final InventoryMovementRepository movementRepository;

    public InventoryService(
            ProductRepository productRepository,
            InventoryMovementRepository movementRepository) {
        this.productRepository = productRepository;
        this.movementRepository = movementRepository;
    }

    @Transactional
    public InventoryMovementResponse stockIn(InventoryStockRequest request) {

        Product product = getProductForUpdate(request.productId());

        int previous = product.getStockQuantity();
        int updated = Math.addExact(previous, request.quantity());

        product.setStockQuantity(updated);
        productRepository.save(product);

        return saveMovement(
                product,
                InventoryMovementType.STOCK_IN,
                previous,
                updated,
                request.reason(),
                request.reference()
        );
    }

    @Transactional
    public InventoryMovementResponse stockOut(InventoryStockRequest request) {

        Product product = getProductForUpdate(request.productId());

        int previous = product.getStockQuantity();

        if (request.quantity() > previous) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient stock. Available quantity: " + previous
            );
        }

        int updated = previous - request.quantity();

        product.setStockQuantity(updated);
        productRepository.save(product);

        return saveMovement(
                product,
                InventoryMovementType.STOCK_OUT,
                previous,
                updated,
                request.reason(),
                request.reference()
        );
    }

    @Transactional
    public InventoryMovementResponse adjust(InventoryAdjustmentRequest request) {

        Product product = getProductForUpdate(request.productId());

        int previous = product.getStockQuantity();
        int updated = request.newStockQuantity();

        if (previous == updated) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The new stock quantity is the same as the current quantity."
            );
        }

        product.setStockQuantity(updated);
        productRepository.save(product);

        return saveMovement(
                product,
                InventoryMovementType.ADJUSTMENT,
                previous,
                updated,
                request.reason(),
                request.reference()
        );
    }

    @Transactional
    public List<InventoryStockResponse> getAllStock() {

        return productRepository.findAll(
                        Sort.by(Sort.Direction.ASC, "name"))
                .stream()
                .map(this::toStockResponse)
                .toList();
    }

    @Transactional
    public List<InventoryStockResponse> getLowStock() {

        return productRepository.findAll()
                .stream()
                .filter(product ->
                        product.getStockQuantity()
                                <= product.getMinimumStockLevel())
                .map(this::toStockResponse)
                .toList();
    }

    @Transactional
    public List<InventoryMovementResponse> getProductMovements(Long productId) {

        getProduct(productId);

        return movementRepository
                .findByProductIdOrderByCreatedAtDesc(productId)
                .stream()
                .map(this::toMovementResponse)
                .toList();
    }

    // Used for read-only product lookups.
    private Product getProduct(Long productId) {

        return productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found with ID: " + productId
                ));
    }

    // Used for stock-changing operations.
    // The database row remains locked until the transaction completes.
    private Product getProductForUpdate(Long productId) {

        return productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found with ID: " + productId
                ));
    }

    private InventoryMovementResponse saveMovement(
            Product product,
            InventoryMovementType type,
            int previous,
            int updated,
            String reason,
            String reference) {

        InventoryMovement movement = new InventoryMovement();

        movement.setProduct(product);
        movement.setMovementType(type);
        movement.setPreviousQuantity(previous);
        movement.setQuantityChange(updated - previous);
        movement.setNewQuantity(updated);
        movement.setReason(reason);
        movement.setReference(reference);
        movement.setPerformedBy(currentUsername());

        return toMovementResponse(movementRepository.save(movement));
    }

    private String currentUsername() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return "SYSTEM";
        }

        return authentication.getName();
    }

    private InventoryStockResponse toStockResponse(Product product) {

        return new InventoryStockResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getStockQuantity(),
                product.getMinimumStockLevel(),
                product.getStockQuantity() <= product.getMinimumStockLevel()
        );
    }

    private InventoryMovementResponse toMovementResponse(
            InventoryMovement movement) {

        Product product = movement.getProduct();

        return new InventoryMovementResponse(
                movement.getId(),
                product.getId(),
                product.getSku(),
                product.getName(),
                movement.getMovementType(),
                movement.getPreviousQuantity(),
                movement.getQuantityChange(),
                movement.getNewQuantity(),
                movement.getReason(),
                movement.getReference(),
                movement.getPerformedBy(),
                movement.getCreatedAt()
        );
    }
}
