package com.aarah.backend.product.dto;

import com.aarah.backend.category.dto.CategorySummary;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO returned for ADMIN product listing/detail.
 */
public class AdminProductResponse {

    private Long id;
    private String name;
    private String slug;
    private String description;
    private String shortDescription;
    private String sku;
    private String barcode;
    private BigDecimal price;
    private BigDecimal mrp;
    private BigDecimal costPrice;
    private Integer gstPercent;
    private String hsnCode;
    private String fabric;
    private String status;
    private Boolean featured;
    private String tags;
    private CategorySummary category;
    private Boolean isActive;
    private Boolean isBestSeller;
    private Boolean isNewArrival;
    private Double rating;
    private Integer totalStock;
    private Seo seo;
    private List<ProductImageResponse> images;
    private List<ProductSizeResponse> variants;

    public AdminProductResponse(Long id,
                                String name,
                                String slug,
                                String description,
                                String shortDescription,
                                String sku,
                                String barcode,
                                BigDecimal price,
                                BigDecimal mrp,
                                BigDecimal costPrice,
                                Integer gstPercent,
                                String hsnCode,
                                String fabric,
                                String status,
                                Boolean featured,
                                String tags,
                                CategorySummary category,
                                Boolean isActive,
                                Boolean isBestSeller,
                                Boolean isNewArrival,
                                Double rating,
                                Integer totalStock,
                                Seo seo,
                                List<ProductImageResponse> images,
                                List<ProductSizeResponse> variants) {

        this.id = id;
        this.name = name;
        this.slug = slug;
        this.description = description;
        this.shortDescription = shortDescription;
        this.sku = sku;
        this.barcode = barcode;
        this.price = price;
        this.mrp = mrp;
        this.costPrice = costPrice;
        this.gstPercent = gstPercent;
        this.hsnCode = hsnCode;
        this.fabric = fabric;
        this.status = status;
        this.featured = featured;
        this.tags = tags;
        this.category = category;
        this.isActive = isActive;
        this.isBestSeller = isBestSeller;
        this.isNewArrival = isNewArrival;
        this.rating = rating;
        this.totalStock = totalStock;
        this.seo = seo;
        this.images = images;
        this.variants = variants;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
    }

    public String getDescription() {
        return description;
    }

    public String getShortDescription() {
        return shortDescription;
    }

    public String getSku() {
        return sku;
    }

    public String getBarcode() {
        return barcode;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getMrp() {
        return mrp;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public Integer getGstPercent() {
        return gstPercent;
    }

    public String getHsnCode() {
        return hsnCode;
    }

    public String getFabric() {
        return fabric;
    }

    public String getStatus() {
        return status;
    }

    public Boolean getFeatured() {
        return featured;
    }

    public String getTags() {
        return tags;
    }

    public CategorySummary getCategory() {
        return category;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public Boolean getIsBestSeller() {
        return isBestSeller;
    }

    public Boolean getIsNewArrival() {
        return isNewArrival;
    }

    public Double getRating() {
        return rating;
    }

    public Integer getTotalStock() {
        return totalStock;
    }

    public Seo getSeo() {
        return seo;
    }

    public List<ProductImageResponse> getImages() {
        return images;
    }

    public List<ProductSizeResponse> getVariants() {
        return variants;
    }

    public record Seo(String title, String description, String keywords, String slug) {
    }
}
