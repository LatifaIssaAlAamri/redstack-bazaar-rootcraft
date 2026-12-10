package com.redstack.redstackbazaar.dto;

import com.redstack.redstackbazaar.enums.Category;

import java.math.BigDecimal;

public class CategoryRevenueResponse {

    public Category category;

    public BigDecimal revenue;

    public CategoryRevenueResponse(
            Category category,
            BigDecimal revenue
    ) {

        this.category = category;
        this.revenue = revenue;
    }
}