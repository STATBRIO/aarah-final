package com.aarah.backend.storefront.controller;

import com.aarah.backend.category.dto.CategoryResponse;
import com.aarah.backend.category.service.CategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/storefront/categories")
public class StorefrontCategoryController {

    private final CategoryService categoryService;

    public StorefrontCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<CategoryResponse> list() {
        List<CategoryResponse> flat = categoryService.getAllCategories();
        Map<Long, CategoryResponse> byId = new HashMap<>();
        List<CategoryResponse> roots = new ArrayList<>();

        for (CategoryResponse row : flat) {
            row.setChildren(new ArrayList<>());
            byId.put(row.getId(), row);
        }

        for (CategoryResponse row : flat) {
            Long parentId = row.getParentId();
            if (parentId == null) {
                roots.add(row);
                continue;
            }
            CategoryResponse parent = byId.get(parentId);
            if (parent == null) {
                roots.add(row);
                continue;
            }
            parent.getChildren().add(row);
        }

        roots.sort(Comparator.comparing(CategoryResponse::getName, String.CASE_INSENSITIVE_ORDER));
        for (CategoryResponse root : roots) {
            root.getChildren().sort(Comparator.comparing(CategoryResponse::getName, String.CASE_INSENSITIVE_ORDER));
        }
        return roots;
    }
}
