package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.*;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.model.*;
import com.redstack.redstackbazaar.repository.*;
import org.springframework.beans.factory.ObjectProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class OrderService {

    private static final Logger log =
            LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ObjectProvider<OrderInvoiceGateway> invoiceGateway;

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        UserRepository userRepository,
                        ObjectProvider<OrderInvoiceGateway> invoiceGateway) {

        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.invoiceGateway = invoiceGateway;
    }

    @Transactional
    public OrderResponse placeOrder(UUID customerId, OrderRequest request) {

        AppUser customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));

        if (customer.getRole() != Role.CUSTOMER || !customer.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only enabled customers can place orders");
        }

        if (request == null || request.items == null || request.items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Order must contain items");
        }

        CustomerOrder order = new CustomerOrder(customer);

        Set<UUID> productIds = new HashSet<>();

        for (OrderItemRequest item : request.items) {

            if (item == null || item.productId == null || item.quantity <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Invalid order item");
            }

            if (!productIds.add(item.productId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Use one line per product");
            }

            Product product = productRepository.findById(item.productId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Product not found"));

            if (product.getStock() < item.quantity) {
                log.warn("Insufficient stock for product {}", product.getId());

                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Insufficient stock for " + product.getName());
            }

            product.setStock(product.getStock() - item.quantity);

            productRepository.save(product);

            order.addItem(new OrderItem(product, item.quantity));
        }

        order.setTotal(order.subtotal());

        orderRepository.saveAndFlush(order);

        OrderInvoiceGateway gateway = invoiceGateway.getIfAvailable();
        if (gateway == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Invoice service is not integrated yet");
        }
        order.setTotal(gateway.createInvoice(order));

        orderRepository.saveAndFlush(order);

        log.info("Order prepared {}", order.getId());

        return toResponse(order, null, "Order placed successfully");
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> myOrders(AppUser user) {

        if (user.getRole() == Role.ADMIN || user.getRole() == Role.STAFF) {
            return orderRepository.findAll().stream()
                    .map(o -> toResponse(o, null, "Order found")).toList();
        }

        if (user.getRole() == Role.VENDOR) {
            return orderRepository.findByVendorUserId(user.getId()).stream()
                    .map(o -> toResponse(o, user.getId(), "Order found"))
                    .toList();
        }

        return orderRepository.findByCustomerId(user.getId()).stream()
                .map(o -> toResponse(o, null, "Order found")).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID id, AppUser user) {

        CustomerOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"));

        if (user.getRole() == Role.ADMIN || user.getRole() == Role.STAFF) {
            return toResponse(order, null, "Order found");
        }

        if (user.getRole() == Role.CUSTOMER &&
                order.getCustomer().getId().equals(user.getId())) {

            return toResponse(order, null, "Order found");
        }

        if (user.getRole() == Role.VENDOR && order.getItems().stream()
                .anyMatch(i -> belongsToVendor(i, user.getId()))) {

            return toResponse(order, user.getId(), "Order found");
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "You cannot view this order");
    }

    private boolean belongsToVendor(OrderItem item, UUID userId) {

        return item.getProduct().getVendor().getUser().getId().equals(userId);
    }

    private OrderResponse toResponse(CustomerOrder order, UUID vendorUserId,
                                     String message) {

        OrderResponse response = new OrderResponse();

        response.orderId = order.getId();

        response.customerId = vendorUserId == null
                ? order.getCustomer().getId() : null;

        response.status = order.getStatus();

        response.placedAt = order.getPlacedAt();

        response.total = vendorUserId == null ? order.getTotal() : null;

        response.items = order.getItems().stream()
                .filter(i -> vendorUserId == null || belongsToVendor(i, vendorUserId))
                .map(this::toItemResponse).toList();

        response.message = message;

        return response;
    }

    private OrderItemResponse toItemResponse(OrderItem item) {

        OrderItemResponse response = new OrderItemResponse();

        response.productId = item.getProduct().getId();
        response.productName = item.getProduct().getName();
        response.quantity = item.getQuantity();
        response.unitPrice = item.getUnitPrice();
        response.lineTotal = item.lineTotal();

        return response;
    }
}