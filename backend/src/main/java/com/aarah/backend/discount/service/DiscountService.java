package com.aarah.backend.discount.service;

import com.aarah.backend.discount.dto.*;

import java.util.List;

/**
 * Admin and storefront discount operations.
 */
public interface DiscountService {

    List<DiscountResponse> listAll();

    DiscountResponse create(DiscountRequest request);

    DiscountResponse patch(DiscountPatchRequest request);

    void delete(Long id);

    List<DiscountResponse> listActiveStorefront();

    DiscountValidateResponse validate(DiscountValidateRequest request);

    /**
     * @param userId authenticated customer id when available (once-per-customer coupons)
     */
    DiscountValidateResponse validate(DiscountValidateRequest request, Long userId);
}
