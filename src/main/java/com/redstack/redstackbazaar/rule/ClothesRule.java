package com.redstack.redstackbazaar.rule;

import com.redstack.redstackbazaar.dto.ProductRequest;
import com.redstack.redstackbazaar.enums.Category;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class ClothesRule extends BaseCategoryRule {

    @Override
    public Category getCategory() {
        return Category.CLOTHES;
    }

    @Override
    public void validate(ProductRequest request) {
        require(request.size != null && List.of("XS", "S", "M", "L", "XL", "XXL").contains(request.size),
                "Size must be XS to XXL");
    }
}

