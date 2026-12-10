package com.redstack.redstackbazaar.dto;

import com.redstack.redstackbazaar.enums.OrderStatus;
import jakarta.validation.constraints.NotNull;

public class OrderStatusRequest {

    @NotNull
    public OrderStatus status;
}