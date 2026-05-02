package com.aarah.backend.category.service;

import com.aarah.backend.category.dto.CategoryPatchRequest;
import com.aarah.backend.category.dto.CategoryRequest;
import com.aarah.backend.category.dto.CategoryResponse;

import java.util.List;

/**
 * Service interface responsible for category-related business logic.
 *
 * This layer separates controller logic from persistence logic.
 */
public interface CategoryService {

    /**
     * Creates a new category.
     *
     * @param request category creation request
     * @return created category response
     */
    CategoryResponse createCategory(CategoryRequest request);

    /**
     * Updates an existing category.
     *
     * @param id category ID
     * @param request updated data
     * @return updated category
     */
    CategoryResponse updateCategory(Long id, CategoryRequest request);

    /**
     * Retrieves a single category by ID.
     *
     * @param id category ID
     * @return category response
     */
    CategoryResponse getCategory(Long id);

    /**
     * Retrieves all categories.
     *
     * @return list of categories
     */
    List<CategoryResponse> getAllCategories();

    /**
     * Soft deletes a category by marking it inactive.
     *
     * @param id category ID
     */
    void deleteCategory(Long id);

    /**
     * Applies non-null fields from a patch payload.
     *
     * @param request patch body including category id
     * @return updated category
     */
    CategoryResponse patchCategory(CategoryPatchRequest request);
}