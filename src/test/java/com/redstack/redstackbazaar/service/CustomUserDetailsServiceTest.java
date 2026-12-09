package com.redstack.redstackbazaar.service;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.VendorProfile;
import com.redstack.redstackbazaar.repository.UserRepository;
import com.redstack.redstackbazaar.repository.VendorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomUserDetailsServiceTest {

    private UserRepository userRepository;
    private VendorRepository vendorRepository;
    private CustomUserDetailsService service;

    private AppUser user;
    private VendorProfile vendor;

    @BeforeEach
    void setup() {

        userRepository = mock(UserRepository.class);
        vendorRepository = mock(VendorRepository.class);

        service = new CustomUserDetailsService(
                userRepository,
                vendorRepository);

        user = mock(AppUser.class);

        UUID userId = UUID.randomUUID();

        when(user.getId()).thenReturn(userId);

        when(user.getEmail())
                .thenReturn("vendor@example.com");

        when(user.getPasswordHash())
                .thenReturn("test-password-hash");

        when(user.getRole()).thenReturn(Role.VENDOR);

        when(user.isEnabled()).thenReturn(true);

        vendor = new VendorProfile("Test Shop", user);

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(vendorRepository.findByUserId(userId))
                .thenReturn(Optional.of(vendor));
    }

    @Test
    void pendingVendorIsRestricted() {

        vendor.setStatus(VendorStatus.PENDING);

        UserDetails details = service
                .loadUserByUsername(user.getEmail());

        assertTrue(details.getAuthorities().isEmpty());
    }

    @Test
    void approvedVendorHasVendorRole() {

        vendor.setStatus(VendorStatus.APPROVED);

        UserDetails details = service
                .loadUserByUsername(user.getEmail());

        assertTrue(details.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_VENDOR")));
    }

    @Test
    void blockedVendorIsRestricted() {

        vendor.setStatus(VendorStatus.BLOCKED);

        UserDetails details = service
                .loadUserByUsername(user.getEmail());

        assertFalse(details.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_VENDOR")));
    }
}
