package com.redstack.redstackbazaar.controller;

import com.redstack.redstackbazaar.dto.RoleRequest;
import com.redstack.redstackbazaar.dto.UserResponse;
import com.redstack.redstackbazaar.dto.VendorResponse;
import com.redstack.redstackbazaar.dto.VendorStatusRequest;
import com.redstack.redstackbazaar.service.UserService;
import com.redstack.redstackbazaar.service.VendorService;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserService userService;
    private final VendorService vendorService;

    public AdminController(UserService userService,
                           VendorService vendorService) {

        this.userService = userService;
        this.vendorService = vendorService;
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {

        return ResponseEntity.ok(
                userService.getAllUsers());
    }

    @PatchMapping("/users/{id}/role")
    public ResponseEntity<UserResponse> updateRole(
            @PathVariable UUID id,
            @Valid @RequestBody RoleRequest request,
            Principal principal) {

        UserResponse response = userService.updateRole(
                id, request, principal.getName());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/vendors")
    public ResponseEntity<List<VendorResponse>> getAllVendors() {

        return ResponseEntity.ok(
                vendorService.getAllVendors());
    }

    @PatchMapping("/vendors/{id}/status")
    public ResponseEntity<VendorResponse> updateVendorStatus(
            @PathVariable UUID id,
            @Valid @RequestBody VendorStatusRequest request) {

        VendorResponse response = vendorService
                .updateVendorStatus(id, request);

        return ResponseEntity.ok(response);
    }
}
