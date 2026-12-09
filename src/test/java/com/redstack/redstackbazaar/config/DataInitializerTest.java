package com.redstack.redstackbazaar.config;

import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.VendorProfile;
import com.redstack.redstackbazaar.repository.UserRepository;
import com.redstack.redstackbazaar.repository.VendorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.mockito.Mockito.*;

class DataInitializerTest {
    @Test
    void emptyTablesCreateDemoUsersAndVendors() {
        UserRepository users = mock(UserRepository.class);
        VendorRepository vendors = mock(VendorRepository.class);
        PasswordEncoder encoder = new BCryptPasswordEncoder();
        DataInitializer initializer = new DataInitializer(users, vendors, encoder);
        ReflectionTestUtils.setField(initializer, "adminEmail", "admin@example.com");
        ReflectionTestUtils.setField(initializer, "adminPassword", "test-admin-password");
        ReflectionTestUtils.setField(initializer, "demoPassword", "test-demo-password");
        when(users.count()).thenReturn(0L);
        when(vendors.count()).thenReturn(0L);
        when(users.findByEmail(anyString())).thenReturn(Optional.empty());
        when(users.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));

        initializer.run();

        verify(users, times(6)).save(any(AppUser.class));
        verify(users).save(argThat(user -> user.getRole() == Role.ADMIN
                && encoder.matches("test-admin-password", user.getPasswordHash())));
        verify(vendors, times(3)).save(argThat((VendorProfile vendor) ->
                vendor.getStatus() == VendorStatus.APPROVED));
    }

    @Test
    void existingTablesAreNotSeededAgain() {
        UserRepository users = mock(UserRepository.class);
        VendorRepository vendors = mock(VendorRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        DataInitializer initializer = new DataInitializer(users, vendors, encoder);
        ReflectionTestUtils.setField(initializer, "adminEmail", "admin@example.com");
        ReflectionTestUtils.setField(initializer, "adminPassword", "test-admin-password");
        ReflectionTestUtils.setField(initializer, "demoPassword", "test-demo-password");
        when(users.count()).thenReturn(6L);
        when(vendors.count()).thenReturn(3L);
        when(users.findByEmail("admin@example.com")).thenReturn(Optional.of(new AppUser()));

        initializer.run();

        verify(users, never()).save(any(AppUser.class));
        verify(vendors, never()).save(any(VendorProfile.class));
    }
}
