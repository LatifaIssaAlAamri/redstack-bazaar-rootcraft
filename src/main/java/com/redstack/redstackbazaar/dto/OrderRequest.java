package com.redstack.redstackbazaar.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class OrderRequest {

    @NotEmpty
    public List<@NotNull @Valid OrderItemRequest> items;
}