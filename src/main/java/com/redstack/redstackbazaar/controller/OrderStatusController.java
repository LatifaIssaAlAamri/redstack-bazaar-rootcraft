package com.redstack.redstackbazaar.controller;

import com.redstack.redstackbazaar.dto.OrderStatusRequest;
import com.redstack.redstackbazaar.dto.OrderStatusResponse;
import com.redstack.redstackbazaar.service.OrderStatusService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
public class OrderStatusController {

    private final OrderStatusService orderStatusService;

    public OrderStatusController(
            OrderStatusService orderStatusService
    ) {

        this.orderStatusService = orderStatusService;
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderStatusResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody OrderStatusRequest request
    ) {

        return ResponseEntity.ok(
                orderStatusService.updateStatus(id, request)
        );
    }
}