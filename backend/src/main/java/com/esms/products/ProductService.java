package com.esms.products;

import com.esms.categories.Category;
import com.esms.categories.CategoryRepository;
import com.esms.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductResponse create(ProductRequest request) {
        String sku = request.sku().trim();

        if (productRepository.findBySkuIgnoreCase(sku).isPresent()) {
            throw new IllegalArgumentException(
                    "A product with this SKU already exists."
            );
        }

        Category category = getCategory(request.categoryId());

        Product product = new Product();
        product.setSku(sku);
        product.setName(request.name().trim());
        product.setDescription(clean(request.description()));
        product.setCategory(category);
        product.setCostPrice(request.costPrice());
        product.setSellingPrice(request.sellingPrice());
        product.setStockQuantity(0);
        product.setMinimumStockLevel(request.minimumStockLevel());
        product.setActive(request.active() == null || request.active());

        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll(String search) {

        List<Product> products;

        if (search == null || search.isBlank()) {
            products = productRepository.findAll(Sort.by("name"));
        } else {
            String term = search.trim();

            products = productRepository
                    .findBySkuContainingIgnoreCaseOrNameContainingIgnoreCaseOrDescriptionContainingIgnoreCaseOrderByNameAsc(
                            term, term, term
                    );
        }

        return products.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return toResponse(getProduct(id));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findByCategory(Long categoryId) {
        getCategory(categoryId);

        return productRepository.findByCategoryId(categoryId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getProduct(id);
        String sku = request.sku().trim();

        productRepository.findBySkuIgnoreCase(sku)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException(
                            "Another product already uses this SKU."
                    );
                });

        Category category = getCategory(request.categoryId());

        product.setSku(sku);
        product.setName(request.name().trim());
        product.setDescription(clean(request.description()));
        product.setCategory(category);
        product.setCostPrice(request.costPrice());
        product.setSellingPrice(request.sellingPrice());
        product.setMinimumStockLevel(request.minimumStockLevel());

        if (request.active() != null) {
            product.setActive(request.active());
        }

        // Stock quantity is managed by the Inventory module.

        return toResponse(productRepository.save(product));
    }

    public void delete(Long id) {
        Product product = getProduct(id);
        productRepository.delete(product);
    }

    private Product getProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found: " + id));
    }

    private Category getCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found: " + id));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getCostPrice(),
                product.getSellingPrice(),
                product.getStockQuantity(),
                product.getMinimumStockLevel(),
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}