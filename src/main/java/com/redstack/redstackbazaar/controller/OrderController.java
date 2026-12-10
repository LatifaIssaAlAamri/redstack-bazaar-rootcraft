package com.redstack.redstackbazaar.controller;

import com.redstack.redstackbazaar.dto.*;
import com.redstack.redstackbazaar.service.OrderService;
import com.redstack.redstackbazaar.service.UserService;
import jakarta.validation.Valid;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final UserService userService;

    public OrderController(OrderService orderService, UserService userService) {
        this.orderService = orderService;
        this.userService = userService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<OrderResponse> placeOrder(
            @Valid @RequestBody OrderRequest request, Principal principal) {

        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(
                    orderService.placeOrder(userService.findUserByEmail(
                            principal.getName()).getId(), request));

        } catch (OptimisticLockingFailureException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Stock changed. Please try again", e);
        }
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN','STAFF','VENDOR')")
    public ResponseEntity<List<OrderResponse>> myOrders(Principal principal) {

        return ResponseEntity.ok(orderService.myOrders(
                userService.findUserByEmail(principal.getName())));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN','STAFF','VENDOR')")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable UUID id,
                                                  Principal principal) {

        return ResponseEntity.ok(orderService.getOrder(id,
                userService.findUserByEmail(principal.getName())));
    }
}