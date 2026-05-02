package com.aarah.backend.category.repository;

import com.aarah.backend.category.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository responsible for performing database operations
 * related to the Category entity.
 *
 * Spring Data JPA automatically provides CRUD operations.
 */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /**
     * Finds a category by its slug.
     *
     * @param slug SEO friendly slug
     * @return optional category
     */
    Optional<Category> findBySlug(String slug);

    /**
     * Checks whether a category already exists by name.
     *
     * @param name category name
     * @return true if exists
     */
    boolean existsByName(String name);

}