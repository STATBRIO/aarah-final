package com.aarah.backend.shipping.impl;

import com.aarah.backend.address.entity.Address;
import com.aarah.backend.shipping.ShippingCostService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Config-driven flat shipping; replace with carrier integration when needed.
 */
@Service
public class ShippingCostServiceImpl implements ShippingCostService {

    private final BigDecimal standardRate;

    public ShippingCostServiceImpl(@Value("${aarah.shipping.standard-rate:0}") BigDecimal standardRate) {
        this.standardRate = standardRate != null ? standardRate : BigDecimal.ZERO;
    }

    @Override
    public BigDecimal calculate(Address address) {
        if (address == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return standardRate.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
}
