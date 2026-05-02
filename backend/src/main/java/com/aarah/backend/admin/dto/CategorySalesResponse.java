package com.aarah.backend.admin.dto;

import java.math.BigDecimal;

public record CategorySalesResponse(String category, double percentage, BigDecimal revenue) {}
