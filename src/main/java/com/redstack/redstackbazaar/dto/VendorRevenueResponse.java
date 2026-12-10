package com.redstack.redstackbazaar.dto;

import java.math.BigDecimal;
import java.util.UUID;

public class VendorRevenueResponse {

    public UUID vendorId;

    public String shopName;

    public BigDecimal revenue;

    public VendorRevenueResponse(
            UUID vendorId,
            String shopName,
            BigDecimal revenue
    ) {

        this.vendorId = vendorId;
        this.shopName = shopName;
        this.revenue = revenue;
    }
}