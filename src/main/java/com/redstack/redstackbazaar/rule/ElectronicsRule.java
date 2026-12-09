package com.redstack.redstackbazaar.rule;


import com.redstack.redstackbazaar.dto.ProductRequest;
import com.redstack.redstackbazaar.enums.Category;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

@Component
public class ElectronicsRule extends BaseCategoryRule {

    @Override
    public Category getCategory() {
        return Category.ELECTRONICS;
    }

    @Override
    public void validate(ProductRequest request) {
        require(request.warrantyMonths != null && request.warrantyMonths >= 1,
                "Warranty must be at least one month");
    }

    @Override
    public BigDecimal calculateFee(BigDecimal lineTotal) {
        return lineTotal.multiply(new BigDecimal("0.02"));
    }
}

