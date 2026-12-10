package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.OrderStatusRequest;
import com.redstack.redstackbazaar.dto.OrderStatusResponse;
import com.redstack.redstackbazaar.enums.OrderStatus;
import com.redstack.redstackbazaar.model.CustomerOrder;
import com.redstack.redstackbazaar.model.OrderItem;
import com.redstack.redstackbazaar.model.Product;
import com.redstack.redstackbazaar.repository.OrderRepository;
import com.redstack.redstackbazaar.repository.ProductRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class OrderStatusService {

    private static final Logger log =
            LoggerFactory.getLogger(OrderStatusService.class);

    private final OrderRepository orderRepository;

    private final ProductRepository productRepository;

    public OrderStatusService(
            OrderRepository orderRepository,
            ProductRepository productRepository
    ) {

        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public OrderStatusResponse updateStatus(
            UUID orderId,
            OrderStatusRequest request
    ) {

        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));

        OrderStatus previousStatus = order.getStatus();

        OrderStatus newStatus = request.status;

        if (!isValidTransition(previousStatus, newStatus)) {

            log.warn(
                    "Invalid order status transition: {} to {}",
                    previousStatus,
                    newStatus
            );

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid order status transition"
            );
        }

        if (newStatus == OrderStatus.CANCELLED) {

            restoreStock(order);
        }

        order.setStatus(newStatus);

        orderRepository.saveAndFlush(order);

        log.info(
                "Order {} status changed from {} to {}",
                orderId,
                previousStatus,
                newStatus
        );

        OrderStatusResponse response =
                new OrderStatusResponse();

        response.orderId = order.getId();
        response.previousStatus = previousStatus;
        response.status = newStatus;
        response.message = "Order status updated successfully";

        return response;
    }

    private boolean isValidTransition(
            OrderStatus currentStatus,
            OrderStatus newStatus
    ) {

        if (currentStatus == OrderStatus.PLACED) {

            return newStatus == OrderStatus.PAID ||
                    newStatus == OrderStatus.CANCELLED;
        }

        if (currentStatus == OrderStatus.PAID) {

            return newStatus == OrderStatus.SHIPPED ||
                    newStatus == OrderStatus.CANCELLED;
        }

        if (currentStatus == OrderStatus.SHIPPED) {

            return newStatus == OrderStatus.DELIVERED;
        }

        return false;
    }

    private void restoreStock(CustomerOrder order) {

        for (OrderItem item : order.getItems()) {

            Product product = item.getProduct();

            product.setStock(
                    product.getStock() + item.getQuantity()
            );

            productRepository.save(product);

            log.info(
                    "Restored {} units to product {}",
                    item.getQuantity(),
                    product.getId()
            );
        }
    }
}
