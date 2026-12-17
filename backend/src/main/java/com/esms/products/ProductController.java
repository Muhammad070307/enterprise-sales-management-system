package com.esms.products;

import com.esms.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

   @GetMapping
@PreAuthorize("hasAuthority('products.view')")
public ApiResponse<List<ProductResponse>> findAll(
        @RequestParam(required = false) String search) {
    return ApiResponse.success("Products retrieved successfully.",
            productService.findAll(search));
}

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('products.view')")
    public ApiResponse<ProductResponse> findById(@PathVariable Long id) {
        return ApiResponse.success("Product retrieved successfully.",
                productService.findById(id));
    }

    @GetMapping("/category/{categoryId}")
    @PreAuthorize("hasAuthority('products.view')")
    public ApiResponse<List<ProductResponse>> findByCategory(
            @PathVariable Long categoryId) {
        return ApiResponse.success("Products retrieved successfully.",
                productService.findByCategory(categoryId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('products.create')")
    public ApiResponse<ProductResponse> create(
            @Valid @RequestBody ProductRequest request) {
        return ApiResponse.success("Product created successfully.",
                productService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('products.update')")
    public ApiResponse<ProductResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {
        return ApiResponse.success("Product updated successfully.",
                productService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('products.delete')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return ApiResponse.success("Product deleted successfully.", null);
    }
}