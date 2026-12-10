package com.redstack.redstackbazaar.dto;

import com.redstack.redstackbazaar.enums.OrderStatus;

import java.util.UUID;

public class OrderStatusResponse {

    public UUID orderId;

    public OrderStatus previousStatus;

    public OrderStatus status;

    public String message;
}