package com.redstack.redstackbazaar.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public class OrderItemRequest {

    @NotNull
    public UUID productId;

    @Positive
    public int quantity;
}