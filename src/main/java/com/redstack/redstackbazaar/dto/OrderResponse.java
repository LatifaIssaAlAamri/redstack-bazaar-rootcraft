package com.redstack.redstackbazaar.dto;

import com.redstack.redstackbazaar.enums.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class OrderResponse {

    public UUID orderId;

    public UUID customerId;

    public OrderStatus status;

    public LocalDateTime placedAt;

    public BigDecimal total;

    public List<OrderItemResponse> items;

    public String message;
}