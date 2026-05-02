package com.aarah.backend.admin.dto;

/**
 * Top-selling product row.
 */
public class TopProductResponse {

    private Long productId;
    private String productName;
    private long quantitySold;

    public TopProductResponse(Long productId, String productName, long quantitySold) {
        this.productId = productId;
        this.productName = productName;
        this.quantitySold = quantitySold;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public long getQuantitySold() {
        return quantitySold;
    }
}
