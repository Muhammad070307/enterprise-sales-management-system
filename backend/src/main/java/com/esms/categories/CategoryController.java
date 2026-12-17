package com.esms.categories;

import com.esms.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

   @GetMapping
@PreAuthorize("hasAuthority('categories.view')")
public ApiResponse<List<CategoryResponse>> findAll(
        @RequestParam(required = false) String search) {
    return ApiResponse.success("Categories retrieved successfully.",
            categoryService.findAll(search));
}

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('categories.view')")
    public ApiResponse<CategoryResponse> findById(@PathVariable Long id) {
        return ApiResponse.success("Category retrieved successfully.",
                categoryService.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('categories.manage')")
    public ApiResponse<CategoryResponse> create(
            @Valid @RequestBody CategoryRequest request) {
        return ApiResponse.success("Category created successfully.",
                categoryService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('categories.manage')")
    public ApiResponse<CategoryResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request) {
        return ApiResponse.success("Category updated successfully.",
                categoryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('categories.manage')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return ApiResponse.success("Category deleted successfully.", null);
    }
}