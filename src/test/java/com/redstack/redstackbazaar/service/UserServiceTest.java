package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.SignupRequest;
import com.redstack.redstackbazaar.dto.RoleRequest;
import com.redstack.redstackbazaar.dto.UserResponse;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.VendorProfile;
import com.redstack.redstackbazaar.repository.UserRepository;
import com.redstack.redstackbazaar.repository.VendorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceTest {

    private UserRepository userRepository;
    private VendorRepository vendorRepository;
    private PasswordEncoder passwordEncoder;
    private UserService userService;

    @BeforeEach
    void setup() {

        userRepository = mock(UserRepository.class);
        vendorRepository = mock(VendorRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();

        userService = new UserService(
                userRepository,
                vendorRepository,
                passwordEncoder);
    }

    @Test
    void customerCanSignup() {

        SignupRequest request = new SignupRequest();

        request.fullName = "Salma";
        request.email = "salma@example.com";
        request.password = "unit-test-password";
        request.role = Role.CUSTOMER;

        when(userRepository.findByEmail(request.email))
                .thenReturn(Optional.empty());

        UserResponse response = userService.signup(request);

        assertEquals(Role.CUSTOMER, response.role);

        assertEquals(request.email, response.email);

        verify(userRepository).save(argThat(user ->
                passwordEncoder.matches(
                        request.password,
                        user.getPasswordHash())
        ));
    }

    @Test
    void adminCannotSignup() {

        SignupRequest request = new SignupRequest();

        request.fullName = "Test Admin";
        request.email = "test@example.com";
        request.password = "unit-test-password";
        request.role = Role.ADMIN;

        when(userRepository.findByEmail(request.email))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> userService.signup(request));

        verify(userRepository, never())
                .save(any(AppUser.class));
    }

    @Test
    void duplicateEmailIsRejected() {

        SignupRequest request = new SignupRequest();

        request.fullName = "Salma";
        request.email = "salma@example.com";
        request.password = "unit-test-password";
        request.role = Role.CUSTOMER;

        when(userRepository.findByEmail(request.email))
                .thenReturn(Optional.of(new AppUser()));

        assertThrows(
                ResponseStatusException.class,
                () -> userService.signup(request));

        verify(userRepository, never())
                .save(any(AppUser.class));
    }

    @Test
    void vendorRequiresShopName() {

        SignupRequest request = new SignupRequest();

        request.fullName = "Aisha";
        request.email = "aisha@example.com";
        request.password = "unit-test-password";
        request.role = Role.VENDOR;

        when(userRepository.findByEmail(request.email))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> userService.signup(request));
    }

    @Test
    void newVendorIsPending() {

        SignupRequest request = new SignupRequest();

        request.fullName = "Aisha";
        request.email = "aisha@example.com";
        request.password = "unit-test-password";
        request.role = Role.VENDOR;
        request.shopName = "Aisha Shop";

        when(userRepository.findByEmail(request.email))
                .thenReturn(Optional.empty());

        userService.signup(request);

        verify(vendorRepository).save(
                argThat((VendorProfile vendor) ->
                        vendor.getStatus().name()
                                .equals("PENDING")));
    }
    @Test
    void adminCanChangeCustomerToStaff() {
        UUID id = UUID.randomUUID();
        AppUser user = new AppUser("Customer", "customer@example.com", "test-hash", Role.CUSTOMER);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        RoleRequest request = new RoleRequest();
        request.role = Role.STAFF;
        assertEquals(Role.STAFF, userService.updateRole(id, request, "admin@example.com").role);
        verify(userRepository).save(user);
    }
}
