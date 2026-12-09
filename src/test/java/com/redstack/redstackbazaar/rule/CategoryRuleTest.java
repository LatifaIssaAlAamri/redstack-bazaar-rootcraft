package com.redstack.redstackbazaar.rule;

import com.redstack.redstackbazaar.dto.ProductRequest;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class CategoryRuleTest {
    @Test
    void clothesRequireValidSize() {
        ProductRequest request = new ProductRequest();
        ClothesRule rule = new ClothesRule();
        assertThrows(ResponseStatusException.class, () -> rule.validate(request));
        request.size = "L";
        assertDoesNotThrow(() -> rule.validate(request));
    }

    @Test
    void electronicsRequireWarranty() {
        ProductRequest request = new ProductRequest();
        ElectronicsRule rule = new ElectronicsRule();
        request.warrantyMonths = 0;
        assertThrows(ResponseStatusException.class, () -> rule.validate(request));
        request.warrantyMonths = 12;
        assertDoesNotThrow(() -> rule.validate(request));
        assertEquals(0, rule.calculateFee(new BigDecimal("100"))
                .compareTo(new BigDecimal("2")));
    }

    @Test
    void furnitureRequiresMaterial() {
        ProductRequest request = new ProductRequest();
        FurnitureRule rule = new FurnitureRule();
        assertThrows(ResponseStatusException.class, () -> rule.validate(request));
        request.material = "Oak";
        assertDoesNotThrow(() -> rule.validate(request));
        assertEquals(0, rule.calculateFee(BigDecimal.TEN)
                .compareTo(new BigDecimal("5")));
    }

    @Test
    void toysRequireValidAge() {
        ProductRequest request = new ProductRequest();
        ToysRule rule = new ToysRule();
        request.minAge = 19;
        assertThrows(ResponseStatusException.class, () -> rule.validate(request));
        request.minAge = 6;
        assertDoesNotThrow(() -> rule.validate(request));
    }
}


