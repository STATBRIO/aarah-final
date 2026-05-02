package com.aarah.backend.shipping;

import com.aarah.backend.address.entity.Address;

import java.math.BigDecimal;

/**
 * Shipping charge used at checkout; integrates with coupon {@code FREE_SHIPPING}.
 */
public interface ShippingCostService {

    /**
     * Standard shipping charge for an address (before coupons). Implementations may use zones, weight, etc.
     */
    BigDecimal calculate(Address address);
}
