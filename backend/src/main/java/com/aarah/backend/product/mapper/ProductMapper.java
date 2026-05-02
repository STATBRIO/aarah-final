package com.aarah.backend.product.mapper;

import com.aarah.backend.category.dto.CategorySummary;
import com.aarah.backend.category.entity.Category;
import com.aarah.backend.product.dto.AdminProductResponse;
import com.aarah.backend.product.dto.ProductImageResponse;
import com.aarah.backend.product.dto.ProductRequest;
import com.aarah.backend.product.dto.ProductResponse;
import com.aarah.backend.product.entity.Product;

import java.util.List;

/**
 * Utility class responsible for converting between
 * Product entities and DTO objects.
 */
public class ProductMapper {

    public static Product toEntity(ProductRequest request, Category category) {

        Product product = new Product();

        product.setName(request.getName());
        product.setSlug(generateSlug(request.getName()));
        product.setDescription(request.getDescription());
        product.setFabric(request.getFabric());
        product.setCategory(category);
        product.setIsActive(true);
        product.setBestSeller(request.getBestSeller());
        product.setNewArrival(request.getNewArrival());
        product.setRating(request.getRating());

        return product;
    }

    public static ProductResponse toResponse(Product product, String imageUrl) {

        CategorySummary categorySummary = null;

        if (product.getCategory() != null) {
            categorySummary = new CategorySummary(
                    product.getCategory().getId(),
                    product.getCategory().getName(),
                    product.getCategory().getSlug()
            );
        }

        var variantDtos = product.getSizes() == null
                ? List.<com.aarah.backend.product.dto.ProductSizeResponse>of()
                : product.getSizes().stream()
                .filter(s -> Boolean.TRUE.equals(s.getIsActive()))
                .map(ProductSizeMapper::toResponse)
                .toList();
        var imageDtos = imageUrl == null || imageUrl.isBlank()
                ? List.<ProductImageResponse>of()
                : List.of(new ProductImageResponse(null, imageUrl, true, 0));

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                product.getShortDescription(),
                product.getSku(),
                product.getBarcode(),
                product.getPrice(),
                product.getMrp(),
                product.getCostPrice(),
                product.getGstPercent(),
                product.getHsnCode(),
                product.getFabric(),
                categorySummary,
                product.getIsActive(),
                product.getStatus(),
                product.getFeatured(),
                product.getTags(),
                imageUrl,
                product.getBestSeller(),
                product.getNewArrival(),
                product.getRating(),
                product.getSizes() == null ? 0 : product.getSizes().stream().mapToInt(s -> s.getStock() == null ? 0 : s.getStock()).sum(),
                new ProductResponse.Seo(
                        product.getSeoTitle(),
                        product.getSeoDescription(),
                        product.getSeoKeywords(),
                        product.getSeoSlug()
                ),
                variantDtos,
                imageDtos
        );
    }

    public static AdminProductResponse toAdminResponse(Product product) {

        CategorySummary categorySummary = null;

        if (product.getCategory() != null) {
            categorySummary = new CategorySummary(
                    product.getCategory().getId(),
                    product.getCategory().getName(),
                    product.getCategory().getSlug()
            );
        }

        return new AdminProductResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                product.getShortDescription(),
                product.getSku(),
                product.getBarcode(),
                product.getPrice(),
                product.getMrp(),
                product.getCostPrice(),
                product.getGstPercent(),
                product.getHsnCode(),
                product.getFabric(),
                product.getStatus(),
                product.getFeatured(),
                product.getTags(),
                categorySummary,
                product.getIsActive(),
                product.getBestSeller(),
                product.getNewArrival(),
                product.getRating(),
                product.getSizes() == null ? 0 : product.getSizes().stream().mapToInt(s -> s.getStock() == null ? 0 : s.getStock()).sum(),
                new AdminProductResponse.Seo(
                        product.getSeoTitle(),
                        product.getSeoDescription(),
                        product.getSeoKeywords(),
                        product.getSeoSlug()
                ),
                List.of(),
                List.of()
        );
    }

    private static String generateSlug(String name) {

        return name.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}
