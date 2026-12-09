package com.redstack.redstackbazaar.controller;
import com.redstack.redstackbazaar.dto.SignupRequest;
import com.redstack.redstackbazaar.dto.UserResponse;
import com.redstack.redstackbazaar.service.UserService;
import io.swagger.v3.oas.annotations.Operation;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {

        this.userService = userService;
    }

    @Operation(security = {})
    @PostMapping("/auth/signup")
    public ResponseEntity<UserResponse> signup(
            @Valid @RequestBody SignupRequest request) {

        UserResponse response = userService.signup(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserResponse> getCurrentUser(
            Principal principal) {

        UserResponse response = userService
                .getCurrentUser(principal.getName());

        return ResponseEntity.ok(response);
    }
}
