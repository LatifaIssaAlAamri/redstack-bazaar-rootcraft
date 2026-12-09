package com.redstack.redstackbazaar.dto;

import java.math.BigDecimal;
import java.util.UUID;

public class OrderItemResponse {

    public UUID productId;

    public String productName;

    public int quantity;

    public BigDecimal unitPrice;

    public BigDecimal lineTotal;
}