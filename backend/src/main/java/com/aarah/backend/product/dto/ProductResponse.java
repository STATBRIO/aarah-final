package com.aarah.backend.product.dto;

import com.aarah.backend.category.dto.CategorySummary;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO returned to the client when retrieving product information.
 * Prices and colors are on {@link ProductSizeResponse} variants only.
 */
public class ProductResponse {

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
    private CategorySummary category;
    private Boolean isActive;
    private String status;
    private Boolean featured;
    private String tags;
    private String imageUrl;
    private Boolean isBestSeller;
    private Boolean isNewArrival;
    private Double rating;
    private Integer totalStock;
    private Seo seo;
    private List<ProductSizeResponse> variants;
    private List<ProductImageResponse> images;

    public ProductResponse(Long id,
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
                           CategorySummary category,
                           Boolean isActive,
                           String status,
                           Boolean featured,
                           String tags,
                           String imageUrl,
                           Boolean isBestSeller,
                           Boolean isNewArrival,
                           Double rating,
                           Integer totalStock,
                           Seo seo,
                           List<ProductSizeResponse> variants,
                           List<ProductImageResponse> images) {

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
        this.category = category;
        this.isActive = isActive;
        this.status = status;
        this.featured = featured;
        this.tags = tags;
        this.imageUrl = imageUrl;
        this.isBestSeller = isBestSeller;
        this.isNewArrival = isNewArrival;
        this.rating = rating;
        this.totalStock = totalStock;
        this.seo = seo;
        this.variants = variants;
        this.images = images;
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

    public CategorySummary getCategory() {
        return category;
    }

    public Boolean getIsActive() {
        return isActive;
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

    public String getImageUrl() {
        return imageUrl;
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

    public List<ProductSizeResponse> getVariants() {
        return variants;
    }

    public List<ProductImageResponse> getImages() {
        return images;
    }

    public record Seo(String title, String description, String keywords, String slug) {
    }
}
