package com.aarah.backend.admin.controller;

import com.aarah.backend.category.dto.CategoryPatchRequest;
import com.aarah.backend.category.dto.CategoryRequest;
import com.aarah.backend.category.dto.CategoryResponse;
import com.aarah.backend.category.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Category maintenance.
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/categories")
public class AdminCategoryController {

    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<CategoryResponse> list() {
        return categoryService.getAllCategories();
    }

    @PostMapping
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request) {
        return categoryService.createCategory(request);
    }

    @PatchMapping
    public CategoryResponse patch(@Valid @RequestBody CategoryPatchRequest request) {
        return categoryService.patchCategory(request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        categoryService.deleteCategory(id);
    }
}
