package com.redstack.redstackbazaar.rule;


import com.redstack.redstackbazaar.dto.ProductRequest;
import com.redstack.redstackbazaar.enums.Category;
import org.springframework.stereotype.Component;

@Component
public class ToysRule extends BaseCategoryRule {

    @Override
    public Category getCategory() {
        return Category.TOYS;
    }

    @Override
    public void validate(ProductRequest request) {
        require(request.minAge != null && request.minAge >= 0 && request.minAge <= 18,
                "Minimum age must be 0 to 18");
    }
}

