package com.redstack.redstackbazaar.config;

import com.redstack.redstackbazaar.dto.*;
import com.redstack.redstackbazaar.repository.*;
import com.redstack.redstackbazaar.service.OrderService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.ObjectProvider;
import com.redstack.redstackbazaar.service.OrderInvoiceGateway;
import com.redstack.redstackbazaar.enums.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;

@Component
@org.springframework.context.annotation.Profile("!order-test")
public class OrderDataInitializer {

    private final OrderRepository orders;
    private final ProductRepository products;
    private final UserRepository users;
    private final OrderService service;
    private final ObjectProvider<OrderInvoiceGateway> invoiceGateway;
    private static final Logger log = LoggerFactory.getLogger(OrderDataInitializer.class);

    public OrderDataInitializer(OrderRepository orders,
                                ProductRepository products, UserRepository users,
                                OrderService service, ObjectProvider<OrderInvoiceGateway> invoiceGateway) {

        this.orders = orders;
        this.products = products;
        this.users = users;
        this.service = service;
        this.invoiceGateway = invoiceGateway;
    }

    @Order(100)
    @EventListener(ApplicationReadyEvent.class)
    public void seedOrders() {

        if (orders.count() != 0) return;

        if (invoiceGateway.getIfAvailable() == null) {
            log.warn("Demo orders skipped until F11 invoice service is integrated");
            return;
        }
        var customer = users.findAll().stream()
                .filter(u -> u.getRole() == Role.CUSTOMER && u.isEnabled())
                .findFirst().orElse(null);
        if (customer == null) {
            log.warn("Demo orders skipped: no enabled customer");
            return;
        }

        var available = products.findAll().stream()
                .filter(p -> p.getStock() >= 2).limit(2).toList();

        for (var product : available) {

            OrderItemRequest item = new OrderItemRequest();

            item.productId = product.getId();
            item.quantity = 1;

            OrderRequest request = new OrderRequest();

            request.items = List.of(item);

            service.placeOrder(customer.getId(), request);
        }
    }
}