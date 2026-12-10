package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.RoleRequest;
import com.redstack.redstackbazaar.dto.SignupRequest;
import com.redstack.redstackbazaar.dto.UserResponse;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.VendorProfile;
import com.redstack.redstackbazaar.repository.UserRepository;
import com.redstack.redstackbazaar.repository.VendorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceEdgeTest {

    private UserRepository users;
    private VendorRepository vendors;
    private UserService service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        vendors = mock(VendorRepository.class);
        service = new UserService(users, vendors, new BCryptPasswordEncoder());
    }

    @Test
    void adminCannotChangeOwnRole() {
        AppUser admin = user("Admin", "admin@example.com", Role.ADMIN);
        when(users.findById(admin.getId())).thenReturn(Optional.of(admin));
        RoleRequest request = new RoleRequest();
        request.role = Role.STAFF;

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updateRole(admin.getId(), request, admin.getEmail()));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(users, never()).save(any(AppUser.class));
    }

    @Test
    void updateRoleOfMissingUserReturns404() {
        UUID missing = UUID.randomUUID();
        when(users.findById(missing)).thenReturn(Optional.empty());
        RoleRequest request = new RoleRequest();
        request.role = Role.STAFF;

        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class,
                        () -> service.updateRole(missing, request, "admin@example.com"))
                        .getStatusCode());
    }

    @Test
    void promotingToVendorRequiresShopName() {
        AppUser customer = user("Customer", "customer@example.com", Role.CUSTOMER);
        when(users.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(vendors.findByUserId(customer.getId())).thenReturn(Optional.empty());
        RoleRequest request = new RoleRequest();
        request.role = Role.VENDOR;

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> service.updateRole(customer.getId(), request, "admin@example.com"))
                        .getStatusCode());
        verify(users, never()).save(any(AppUser.class));
        verify(vendors, never()).save(any(VendorProfile.class));
    }

    @Test
    void promotingToVendorWithShopNameCreatesPendingProfile() {
        AppUser customer = user("Customer", "customer@example.com", Role.CUSTOMER);
        when(users.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(vendors.findByUserId(customer.getId())).thenReturn(Optional.empty());
        RoleRequest request = new RoleRequest();
        request.role = Role.VENDOR;
        request.shopName = "New Shop";

        UserResponse response = service.updateRole(customer.getId(), request, "admin@example.com");

        assertEquals(Role.VENDOR, response.role);
        verify(vendors).save(argThat(vendor ->
                vendor.getStatus() == VendorStatus.PENDING
                        && "New Shop".equals(vendor.getShopName())));
        verify(users).save(customer);
    }

    @Test
    void demotingVendorBlocksItsShop() {
        AppUser vendor = user("Vendor", "vendor@example.com", Role.VENDOR);
        VendorProfile profile = new VendorProfile("Shop", vendor);
        profile.setStatus(VendorStatus.APPROVED);
        when(users.findById(vendor.getId())).thenReturn(Optional.of(vendor));
        when(vendors.findByUserId(vendor.getId())).thenReturn(Optional.of(profile));
        RoleRequest request = new RoleRequest();
        request.role = Role.CUSTOMER;

        UserResponse response = service.updateRole(vendor.getId(), request, "admin@example.com");

        assertEquals(Role.CUSTOMER, response.role);
        assertEquals(VendorStatus.BLOCKED, profile.getStatus());
        verify(vendors).save(profile);
    }

    @Test
    void signupRejectsPasswordLongerThan72Bytes() {
        SignupRequest request = new SignupRequest();
        request.fullName = "Long Password";
        request.email = "long@example.com";
        request.password = "a".repeat(73);
        request.role = Role.CUSTOMER;
        when(users.findByEmail(request.email)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> service.signup(request)).getStatusCode());
        verify(users, never()).save(any(AppUser.class));
    }

    @Test
    void signupStoresEmailInLowerCase() {
        SignupRequest request = new SignupRequest();
        request.fullName = "Mixed Case";
        request.email = "MiXeD@Example.COM";
        request.password = "long-enough-password";
        request.role = Role.CUSTOMER;
        when(users.findByEmail("mixed@example.com")).thenReturn(Optional.empty());

        UserResponse response = service.signup(request);

        assertEquals("mixed@example.com", response.email);
        verify(users).save(argThat(user ->
                "mixed@example.com".equals(user.getEmail())));
    }

    private AppUser user(String name, String email, Role role) {
        AppUser user = new AppUser(name, email, "hash", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
