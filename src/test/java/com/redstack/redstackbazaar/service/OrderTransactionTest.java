package com.redstack.redstackbazaar.service;
import com.redstack.redstackbazaar.dto.*;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.model.*;
import com.redstack.redstackbazaar.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.ActiveProfiles;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named = "RUN_ORDER_DB_TESTS", matches = "true")
@SpringBootTest
@ActiveProfiles("order-test")
class OrderTransactionTest {
    @Autowired OrderService service;
    @Autowired OrderRepository orders;
    @Autowired ProductRepository products;
    @Autowired UserRepository users;
    @MockitoBean OrderInvoiceGateway invoiceGateway;

    @Test void rollsBackStockAndOrderWhenInvoiceFails() {
        AppUser customer = users.findAll().stream()
                .filter(u -> u.getRole() == Role.CUSTOMER && u.isEnabled()).findFirst().orElseThrow();
        Product product = products.findAll().stream().filter(p -> p.getStock() > 0).findFirst().orElseThrow();
        int before = product.getStock();
        long orderCount = orders.count();
        when(invoiceGateway.createInvoice(any(CustomerOrder.class)))
                .thenThrow(new IllegalStateException("Forced invoice failure"));
        OrderItemRequest item = new OrderItemRequest();
        item.productId = product.getId();
        item.quantity = 1;
        OrderRequest request = new OrderRequest();
        request.items = List.of(item);
        assertThrows(IllegalStateException.class, () -> service.placeOrder(customer.getId(), request));
        verify(invoiceGateway).createInvoice(any(CustomerOrder.class));
        assertEquals(before, products.findById(product.getId()).orElseThrow().getStock());
        assertEquals(orderCount, orders.count());
    }
}
