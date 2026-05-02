package com.aarah.backend.admin.dto;

import java.math.BigDecimal;

/**
 * Top spender row for admin customer stats (matches frontend topSpenders item).
 */
public class AdminCustomerTopSpender {

    private String id;
    private String name;
    private BigDecimal spend;
    private String tier;

    public AdminCustomerTopSpender() {
    }

    public AdminCustomerTopSpender(String id, String name, BigDecimal spend, String tier) {
        this.id = id;
        this.name = name;
        this.spend = spend;
        this.tier = tier;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getSpend() {
        return spend;
    }

    public void setSpend(BigDecimal spend) {
        this.spend = spend;
    }

    public String getTier() {
        return tier;
    }

    public void setTier(String tier) {
        this.tier = tier;
    }
}
