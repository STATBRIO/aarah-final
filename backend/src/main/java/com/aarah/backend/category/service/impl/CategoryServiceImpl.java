package com.aarah.backend.category.service.impl;

import com.aarah.backend.category.dto.CategoryPatchRequest;
import com.aarah.backend.category.dto.CategoryRequest;
import com.aarah.backend.category.dto.CategoryResponse;
import com.aarah.backend.category.entity.Category;
import com.aarah.backend.category.mapper.CategoryMapper;
import com.aarah.backend.category.repository.CategoryRepository;
import com.aarah.backend.category.service.CategoryService;
import com.aarah.backend.exception.DuplicateResourceException;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.upload.service.StorageService;
import com.fasterxml.jackson.databind.JsonNode;
import com.aarah.backend.product.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final StorageService storageService;

    public CategoryServiceImpl(CategoryRepository categoryRepository,
                               ProductRepository productRepository,
                               StorageService storageService) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.storageService = storageService;
    }

    @Override
    public CategoryResponse createCategory(CategoryRequest request) {

        if (categoryRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException("Category already exists");
        }

        Category parent = null;

        if (request.getParentId() != null) {
            parent = categoryRepository.findById(request.getParentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent category not found"));
        }

        Category category = new Category();

        category.setName(request.getName());
        category.setSlug(generateSlug(request.getName()));
        category.setDescription(request.getDescription());
        category.setParent(parent);
        category.setIsActive(true);
        Category saved = categoryRepository.save(category);

        long productCount = productRepository.countByCategoryId(saved.getId());
        return CategoryMapper.toResponse(saved, productCount);
    }

    @Override
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {

        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        category.setName(request.getName());
        category.setSlug(generateSlug(request.getName()));
        category.setDescription(request.getDescription());

        if (request.getParentId() != null) {

            Category parent = categoryRepository.findById(request.getParentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent category not found"));

            category.setParent(parent);
        }

        Category updated = categoryRepository.save(category);

        long productCount = productRepository.countByCategoryId(updated.getId());
        return CategoryMapper.toResponse(updated, productCount);
    }

    @Override
    public CategoryResponse getCategory(Long id) {

        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        if (!category.getIsActive()) {
            throw new ResourceNotFoundException("Category not found");
        }

        long productCount = productRepository.countByCategoryId(category.getId());
        return CategoryMapper.toResponse(category, productCount);
    }

    @Override
    public List<CategoryResponse> getAllCategories() {

        return categoryRepository.findAll()
                .stream()
                .map(category -> CategoryMapper.toResponse(
                        category,
                        productRepository.countByCategoryId(category.getId())
                ))
                .toList();
    }

    @Override
    public void deleteCategory(Long id) {

        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        category.setIsActive(false);

        categoryRepository.save(category);
    }

    private String generateSlug(String name) {

        return name.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }

    @Override
    public CategoryResponse patchCategory(CategoryPatchRequest request) {

        Category category = categoryRepository.findById(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        if (request.getName() != null) {
            category.setName(request.getName());
            category.setSlug(generateSlug(request.getName()));
        }
        if (request.getDescription() != null) {
            category.setDescription(request.getDescription());
        }
        if (request.getParentId() != null) {
            Category parent = categoryRepository.findById(request.getParentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent category not found"));
            category.setParent(parent);
        }
        if (request.getIsActive() != null) {
            category.setIsActive(request.getIsActive());
        } else if (request.getStatus() != null) {
            Boolean normalizedStatus = normalizeStatus(request.getStatus());
            if (normalizedStatus != null) {
                category.setIsActive(normalizedStatus);
            }
        }
        if (request.getImage() != null) {
            String image = normalizeMediaField(request.getImage());
            if (image != null) {
                replaceManagedMedia(category.getImage(), image);
                category.setImage(image);
            }
        }
        if (request.getBannerImage() != null) {
            String bannerImage = normalizeMediaField(request.getBannerImage());
            if (bannerImage != null) {
                replaceManagedMedia(category.getBannerImage(), bannerImage);
                category.setBannerImage(bannerImage);
            }
        }

        Category saved = categoryRepository.save(category);
        long productCount = productRepository.countByCategoryId(saved.getId());
        return CategoryMapper.toResponse(saved, productCount);
    }

    private String normalizeMediaField(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String s) {
            String normalized = s.trim();
            return normalized.isEmpty() ? null : normalized;
        }
        if (value instanceof Map<?, ?> map) {
            String url = mapValueToString(map.get("url"));
            if (url != null) {
                return url;
            }
            return mapValueToString(map.get("id"));
        }
        if (value instanceof JsonNode node) {
            String url = jsonNodeText(node.get("url"));
            if (url != null) {
                return url;
            }
            return jsonNodeText(node.get("id"));
        }
        return null;
    }

    private String mapValueToString(Object value) {
        if (value == null) {
            return null;
        }
        String normalized = String.valueOf(value).trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private String jsonNodeText(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        String normalized = node.asText().trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private Boolean normalizeStatus(String status) {
        if (status == null) {
            return null;
        }
        String normalized = status.trim().toLowerCase(Locale.ROOT);
        if ("active".equals(normalized)) {
            return Boolean.TRUE;
        }
        if ("inactive".equals(normalized)) {
            return Boolean.FALSE;
        }
        return null;
    }

    private void replaceManagedMedia(String previousUrl, String nextUrl) {
        if (previousUrl == null || previousUrl.isBlank() || Objects.equals(previousUrl, nextUrl)) {
            return;
        }
        storageService.deleteIfManaged(previousUrl);
    }
}