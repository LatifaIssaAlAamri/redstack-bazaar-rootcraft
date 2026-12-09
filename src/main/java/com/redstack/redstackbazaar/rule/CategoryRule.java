package com.redstack.redstackbazaar.rule;


import com.redstack.redstackbazaar.dto.ProductRequest;
import com.redstack.redstackbazaar.enums.Category;
import java.math.BigDecimal;

public interface CategoryRule {
    Category getCategory();
    void validate(ProductRequest request);
    BigDecimal calculateFee(BigDecimal lineTotal);
}
