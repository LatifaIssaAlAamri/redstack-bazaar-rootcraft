package com.redstack.redstackbazaar.service;
import com.redstack.redstackbazaar.model.OrderItem;
import com.redstack.redstackbazaar.model.Product;
import com.redstack.redstackbazaar.enums.Category;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.assertEquals;
class OrderItemTest {
    @Test void lineTotalUsesOriginalUnitPrice() {
        Product product = new Product();
        product.setPrice(new BigDecimal("5.000"));
        product.setCategory(Category.TOYS);
        OrderItem item = new OrderItem(product, 3);
        product.setPrice(new BigDecimal("9.000"));
        assertEquals(new BigDecimal("15.000"), item.lineTotal());
    }
}
