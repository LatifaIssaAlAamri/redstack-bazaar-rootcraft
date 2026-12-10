package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.OrderItemRequest;
import com.redstack.redstackbazaar.dto.OrderRequest;
import com.redstack.redstackbazaar.dto.OrderResponse;
import com.redstack.redstackbazaar.enums.Category;
import com.redstack.redstackbazaar.enums.OrderStatus;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.CustomerOrder;
import com.redstack.redstackbazaar.model.Invoice;
import com.redstack.redstackbazaar.model.Product;
import com.redstack.redstackbazaar.repository.OrderRepository;
import com.redstack.redstackbazaar.repository.ProductRepository;
import com.redstack.redstackbazaar.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderServiceEdgeTest {

    private OrderRepository orders;
    private ProductRepository products;
    private UserRepository users;
    private InvoiceService invoices;
    private OrderService service;

    private AppUser customer;
    private Product product;

    @BeforeEach
    void setUp() {
        orders = mock(OrderRepository.class);
        products = mock(ProductRepository.class);
        users = mock(UserRepository.class);
        invoices = mock(InvoiceService.class);
        service = new OrderService(orders, products, users, invoices);

        customer = user("Customer", "customer@example.com", Role.CUSTOMER);
        product = product("Doll", "5.000", 10);

        when(users.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(products.findById(product.getId())).thenReturn(Optional.of(product));
        when(products.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));
        when(orders.saveAndFlush(any(CustomerOrder.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void validOrderDecrementsStockAndStoresInvoiceTotal() {
        Invoice invoice = new InvoiceBuilder()
                .invoiceNumber("INV-2026-000100")
                .subtotal(new BigDecimal("10.000"))
                .fees(new BigDecimal("0.500"))
                .build();
        when(invoices.createFor(any(CustomerOrder.class))).thenReturn(invoice);

        OrderResponse response = service.placeOrder(customer.getId(), request(item(product.getId(), 2)));

        assertEquals(8, product.getStock());
        assertEquals(1, response.items.size());
        assertEquals(2, response.items.get(0).quantity);
        assertEquals(OrderStatus.PLACED, response.status);
        assertEquals(invoice.getTotal(), response.total);
        verify(products).save(product);
        verify(invoices).createFor(any(CustomerOrder.class));
    }

    @Test
    void nonCustomerCannotPlaceOrder() {
        AppUser staff = user("Staff", "staff@example.com", Role.STAFF);
        when(users.findById(staff.getId())).thenReturn(Optional.of(staff));

        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class,
                        () -> service.placeOrder(staff.getId(), request(item(product.getId(), 1))))
                        .getStatusCode());
        verify(products, never()).save(any());
    }

    @Test
    void disabledCustomerCannotPlaceOrder() {
        customer.setEnabled(false);

        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class,
                        () -> service.placeOrder(customer.getId(), request(item(product.getId(), 1))))
                        .getStatusCode());
    }

    @Test
    void missingCustomerReturns404() {
        UUID missing = UUID.randomUUID();
        when(users.findById(missing)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class,
                        () -> service.placeOrder(missing, request(item(product.getId(), 1))))
                        .getStatusCode());
    }

    @Test
    void emptyOrderIsRejected() {
        OrderRequest request = new OrderRequest();
        request.items = List.of();

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> service.placeOrder(customer.getId(), request)).getStatusCode());
    }

    @Test
    void nullOrderItemIsRejected() {
        OrderRequest request = new OrderRequest();
        request.items = java.util.Arrays.asList((OrderItemRequest) null);

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> service.placeOrder(customer.getId(), request)).getStatusCode());
    }

    @Test
    void nonPositiveQuantityIsRejected() {
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> service.placeOrder(customer.getId(), request(item(product.getId(), 0))))
                        .getStatusCode());
    }

    @Test
    void duplicateProductLineIsRejected() {
        OrderRequest request = request(item(product.getId(), 1));
        request.items = List.of(item(product.getId(), 1), item(product.getId(), 1));

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> service.placeOrder(customer.getId(), request)).getStatusCode());
    }

    @Test
    void missingProductReturns404() {
        UUID missing = UUID.randomUUID();
        when(products.findById(missing)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class,
                        () -> service.placeOrder(customer.getId(), request(item(missing, 1))))
                        .getStatusCode());
    }

    @Test
    void customerOnlyListsOwnOrders() {
        when(orders.findByCustomerId(customer.getId())).thenReturn(List.of(order(customer)));

        List<OrderResponse> result = service.myOrders(customer);

        assertEquals(1, result.size());
        verify(orders).findByCustomerId(customer.getId());
    }

    @Test
    void adminListsAllOrders() {
        AppUser admin = user("Admin", "admin@example.com", Role.ADMIN);
        when(orders.findAll()).thenReturn(List.of(order(customer)));

        assertEquals(1, service.myOrders(admin).size());
        verify(orders).findAll();
    }

    @Test
    void customerCannotReadAnotherCustomersOrder() {
        AppUser other = user("Other", "other@example.com", Role.CUSTOMER);
        CustomerOrder order = order(other);
        when(orders.findById(order.getId())).thenReturn(Optional.of(order));

        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class,
                        () -> service.getOrder(order.getId(), customer)).getStatusCode());
    }

    @Test
    void customerCanReadOwnOrder() {
        CustomerOrder order = order(customer);
        when(orders.findById(order.getId())).thenReturn(Optional.of(order));

        assertEquals(order.getId(), service.getOrder(order.getId(), customer).orderId);
    }

    @Test
    void missingOrderReturns404() {
        UUID missing = UUID.randomUUID();
        when(orders.findById(missing)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class,
                        () -> service.getOrder(missing, customer)).getStatusCode());
    }

    private OrderRequest request(OrderItemRequest... items) {
        OrderRequest request = new OrderRequest();
        request.items = List.of(items);
        return request;
    }

    private OrderItemRequest item(UUID productId, int quantity) {
        OrderItemRequest item = new OrderItemRequest();
        item.productId = productId;
        item.quantity = quantity;
        return item;
    }

    private AppUser user(String name, String email, Role role) {
        AppUser user = new AppUser(name, email, "hash", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    private Product product(String name, String price, int stock) {
        Product product = new Product();
        ReflectionTestUtils.setField(product, "id", UUID.randomUUID());
        product.setName(name);
        product.setPrice(new BigDecimal(price));
        product.setStock(stock);
        product.setCategory(Category.TOYS);
        return product;
    }

    private CustomerOrder order(AppUser customer) {
        CustomerOrder order = new CustomerOrder(customer);
        ReflectionTestUtils.setField(order, "id", UUID.randomUUID());
        return order;
    }
}
