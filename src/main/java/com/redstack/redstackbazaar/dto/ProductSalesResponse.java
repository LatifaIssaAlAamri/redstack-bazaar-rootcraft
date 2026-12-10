package com.redstack.redstackbazaar.dto;

import java.util.UUID;

public class ProductSalesResponse {

    public UUID productId;

    public String productName;

    public Long totalQuantitySold;

    public ProductSalesResponse(
            UUID productId,
            String productName,
            Long totalQuantitySold
    ) {

        this.productId = productId;
        this.productName = productName;
        this.totalQuantitySold = totalQuantitySold;
    }
}