package com.aarah.backend.cart.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Replaces the customer's cart in one request.
 */
public class StorefrontCartRequest {

    @NotEmpty
    @Valid
    private List<StorefrontCartLineRequest> items;

    public List<StorefrontCartLineRequest> getItems() {
        return items;
    }

    public void setItems(List<StorefrontCartLineRequest> items) {
        this.items = items;
    }
}
