package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.*;
import com.redstack.redstackbazaar.enums.*;
import com.redstack.redstackbazaar.model.*;
import com.redstack.redstackbazaar.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.ActiveProfiles;
import static org.mockito.Mockito.*;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named = "RUN_ORDER_DB_TESTS", matches = "true")
@SpringBootTest
@ActiveProfiles("order-test")
class OrderConcurrencyTest {

    @Autowired OrderService service;
    @Autowired ProductRepository products;
    @Autowired VendorRepository vendors;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired OrderRepository orders;
    @MockitoBean OrderInvoiceGateway invoiceGateway;

    @Test
    void onlyOneCustomerBuysLastUnit() throws Exception {

        String suffix = UUID.randomUUID().toString();

        AppUser first = createCustomer("first-" + suffix);
        AppUser second = createCustomer("second-" + suffix);

        Product product = new Product();

        product.setVendor(vendors.findAll().stream()
                .filter(v -> v.getStatus() == VendorStatus.APPROVED)
                .findFirst().orElseThrow());

        product.setName("Race test " + suffix);
        product.setPrice(new BigDecimal("5.000"));
        product.setCategory(Category.TOYS);
        product.setMinAge(6);
        product.setStock(1);

        UUID productId = products.saveAndFlush(product).getId();

        long ordersBefore = orders.count();
        when(invoiceGateway.createInvoice(any(CustomerOrder.class)))
                .thenAnswer(call -> ((CustomerOrder) call.getArgument(0)).subtotal());

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService pool = Executors.newFixedThreadPool(2);

        try {
            Future<Boolean> a = pool.submit(() -> buy(first.getId(),
                    productId, ready, start));

            Future<Boolean> b = pool.submit(() -> buy(second.getId(),
                    productId, ready, start));

            assertTrue(ready.await(10, TimeUnit.SECONDS));

            start.countDown();

            int successes = (a.get(30, TimeUnit.SECONDS) ? 1 : 0)
                    + (b.get(30, TimeUnit.SECONDS) ? 1 : 0);

            assertEquals(1, successes);

            assertEquals(0, products.findById(productId)
                    .orElseThrow().getStock());

            assertEquals(ordersBefore + 1, orders.count());

            verify(invoiceGateway, times(1)).createInvoice(any(CustomerOrder.class));

        } finally {
            start.countDown();
            pool.shutdownNow();
            pool.awaitTermination(30, TimeUnit.SECONDS);
            orders.deleteAll(orders.findByCustomerId(first.getId()));
            orders.deleteAll(orders.findByCustomerId(second.getId()));
            products.deleteById(productId);
            users.deleteById(first.getId());
            users.deleteById(second.getId());
        }
    }

    private AppUser createCustomer(String name) {

        return users.saveAndFlush(new AppUser(name, name + "@example.com",
                encoder.encode(UUID.randomUUID().toString()), Role.CUSTOMER));
    }

    private boolean buy(UUID customerId, UUID productId,
                        CountDownLatch ready, CountDownLatch start)
            throws InterruptedException {

        OrderItemRequest item = new OrderItemRequest();

        item.productId = productId;
        item.quantity = 1;

        OrderRequest request = new OrderRequest();
        request.items = List.of(item);

        ready.countDown();

        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Start timeout");
        }

        try {
            service.placeOrder(customerId, request);
            return true;

        } catch (OptimisticLockingFailureException e) {
            return false;

        } catch (ResponseStatusException e) {
            if (e.getStatusCode().value() == 409) return false;
            throw e;
        }
    }
}