package com.redstack.redstackbazaar.service;
import com.redstack.redstackbazaar.dto.*;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.model.*;
import com.redstack.redstackbazaar.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderServiceTest {

    @Test
    void rejectsInsufficientStock() {

        OrderRepository orders = mock(OrderRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        UserRepository users = mock(UserRepository.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<OrderInvoiceGateway> invoices = mock(ObjectProvider.class);

        OrderService service = new OrderService(orders, products, users, invoices);

        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        AppUser customer = new AppUser("Test", "test@example.com", "unused",
                Role.CUSTOMER);

        Product product = new Product();
        product.setStock(1);

        when(users.findById(customerId)).thenReturn(Optional.of(customer));
        when(products.findById(productId)).thenReturn(Optional.of(product));

        OrderItemRequest item = new OrderItemRequest();
        item.productId = productId;
        item.quantity = 2;

        OrderRequest request = new OrderRequest();
        request.items = List.of(item);

        var error = assertThrows(ResponseStatusException.class,
                () -> service.placeOrder(customerId, request));

        assertEquals(409, error.getStatusCode().value());

        assertEquals(1, product.getStock());

        verifyNoInteractions(orders, invoices);
    }
}