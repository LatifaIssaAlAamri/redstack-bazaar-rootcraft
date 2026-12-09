package com.redstack.redstackbazaar.dto;

import java.math.BigDecimal;
import com.redstack.redstackbazaar.enums.Category;
import java.util.UUID;

public class ProductResponse {

    public UUID productId;
    public UUID vendorId;
    public String name;
    public String description;
    public BigDecimal price;
    public int stock;
    public Category category;
    public String size;
    public Integer warrantyMonths;
    public String material;
    public Integer minAge;
    public BigDecimal convertedPrice;
    public String currency;
    public String message;
}
