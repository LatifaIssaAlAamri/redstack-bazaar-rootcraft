package com.redstack.redstackbazaar.dto;

import java.util.UUID;

public class LowStockResponse {

    public UUID productId;

    public String productName;

    public int stock;

    public LowStockResponse(
            UUID productId,
            String productName,
            int stock
    ) {

        this.productId = productId;
        this.productName = productName;
        this.stock = stock;
    }
}