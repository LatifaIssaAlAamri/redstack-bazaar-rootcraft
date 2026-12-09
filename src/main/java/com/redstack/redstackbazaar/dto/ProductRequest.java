package com.redstack.redstackbazaar.dto;

import java.math.BigDecimal;
import com.redstack.redstackbazaar.enums.Category;
import jakarta.validation.constraints.*;
import java.util.UUID;

public class ProductRequest {

    @NotBlank
    public String name;

    public String description;

    @NotNull
    @Positive
    @Digits(integer = 16, fraction = 3)
    public BigDecimal price;

    @NotNull
    @PositiveOrZero
    public Integer stock;

    @NotNull
    public Category category;

    public String size;

    public Integer warrantyMonths;

    public String material;

    public Integer minAge;

    public UUID vendorId;
}

