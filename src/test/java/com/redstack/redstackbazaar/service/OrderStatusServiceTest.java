package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.OrderStatusRequest;
import com.redstack.redstackbazaar.dto.OrderStatusResponse;
import com.redstack.redstackbazaar.enums.Category;
import com.redstack.redstackbazaar.enums.OrderStatus;
import com.redstack.redstackbazaar.model.CustomerOrder;
import com.redstack.redstackbazaar.model.OrderItem;
import com.redstack.redstackbazaar.model.Product;
import com.redstack.redstackbazaar.repository.OrderRepository;
import com.redstack.redstackbazaar.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class OrderStatusServiceTest {

    private OrderRepository orderRepository;

    private ProductRepository productRepository;

    private OrderStatusService orderStatusService;

    private UUID orderId;

    private CustomerOrder order;

    @BeforeEach
    void setUp() {

        orderRepository = mock(OrderRepository.class);

        productRepository = mock(ProductRepository.class);

        orderStatusService = new OrderStatusService(
                orderRepository,
                productRepository
        );

        orderId = UUID.randomUUID();

        order = new CustomerOrder();

        order.setStatus(OrderStatus.PLACED);

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));
    }

    @Test
    void shouldChangePlacedToPaid() {

        OrderStatusRequest request = new OrderStatusRequest();

        request.status = OrderStatus.PAID;

        OrderStatusResponse response =
                orderStatusService.updateStatus(orderId, request);

        assertEquals(
                OrderStatus.PLACED,
                response.previousStatus
        );

        assertEquals(
                OrderStatus.PAID,
                order.getStatus()
        );

        verify(orderRepository).saveAndFlush(order);
    }

    @Test
    void shouldChangePaidToShipped() {

        order.setStatus(OrderStatus.PAID);

        OrderStatusRequest request = new OrderStatusRequest();

        request.status = OrderStatus.SHIPPED;

        orderStatusService.updateStatus(orderId, request);

        assertEquals(
                OrderStatus.SHIPPED,
                order.getStatus()
        );
    }

    @Test
    void shouldChangeShippedToDelivered() {

        order.setStatus(OrderStatus.SHIPPED);

        OrderStatusRequest request = new OrderStatusRequest();

        request.status = OrderStatus.DELIVERED;

        orderStatusService.updateStatus(orderId, request);

        assertEquals(
                OrderStatus.DELIVERED,
                order.getStatus()
        );
    }

    @Test
    void shouldRejectPlacedToDelivered() {

        OrderStatusRequest request = new OrderStatusRequest();

        request.status = OrderStatus.DELIVERED;

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderStatusService.updateStatus(
                        orderId, request
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        assertEquals(
                OrderStatus.PLACED,
                order.getStatus()
        );

        verify(orderRepository, never()).saveAndFlush(order);
    }

    @Test
    void shouldCancelOrderAndRestoreStock() {

        Product product = new Product();

        product.setName("Laptop");
        product.setPrice(new BigDecimal("100.000"));
        product.setCategory(Category.ELECTRONICS);
        product.setStock(7);

        OrderItem item = new OrderItem(product, 3);

        order.addItem(item);

        OrderStatusRequest request = new OrderStatusRequest();

        request.status = OrderStatus.CANCELLED;

        orderStatusService.updateStatus(orderId, request);

        assertEquals(
                OrderStatus.CANCELLED,
                order.getStatus()
        );

        assertEquals(10, product.getStock());

        verify(productRepository).save(product);

        verify(orderRepository).saveAndFlush(order);
    }

    @Test
    void shouldRejectCancellationAfterShipping() {

        order.setStatus(OrderStatus.SHIPPED);

        OrderStatusRequest request = new OrderStatusRequest();

        request.status = OrderStatus.CANCELLED;

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderStatusService.updateStatus(
                        orderId, request
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldRejectRepeatedCancellation() {

        order.setStatus(OrderStatus.CANCELLED);

        OrderStatusRequest request = new OrderStatusRequest();

        request.status = OrderStatus.CANCELLED;

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderStatusService.updateStatus(
                        orderId, request
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldReturnNotFoundForMissingOrder() {

        UUID missingId = UUID.randomUUID();

        when(orderRepository.findById(missingId))
                .thenReturn(Optional.empty());

        OrderStatusRequest request = new OrderStatusRequest();

        request.status = OrderStatus.PAID;

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderStatusService.updateStatus(
                        missingId, request
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }
}