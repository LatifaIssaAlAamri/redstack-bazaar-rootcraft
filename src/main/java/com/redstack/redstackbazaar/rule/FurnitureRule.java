package com.redstack.redstackbazaar.rule;

import com.redstack.redstackbazaar.dto.ProductRequest;
import com.redstack.redstackbazaar.enums.Category;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

@Component
public class FurnitureRule extends BaseCategoryRule {

    @Override
    public Category getCategory() {
        return Category.FURNITURE;
    }

    @Override
    public void validate(ProductRequest request) {
        require(request.material != null && !request.material.isBlank(),
                "Material is required");
    }

    @Override
    public BigDecimal calculateFee(BigDecimal lineTotal) {
        return new BigDecimal("5.000");
    }
}
