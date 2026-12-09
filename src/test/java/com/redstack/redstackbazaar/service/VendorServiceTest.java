package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.VendorStatusRequest;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.VendorProfile;
import com.redstack.redstackbazaar.repository.VendorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VendorServiceTest {
    private VendorRepository repository;
    private VendorService service;
    private VendorProfile vendor;
    private UUID id;

    @BeforeEach
    void setup() {
        repository = mock(VendorRepository.class);
        service = new VendorService(repository);
        id = UUID.randomUUID();
        vendor = new VendorProfile("Test Shop", new AppUser("Vendor", "vendor@example.com", "test-hash", Role.VENDOR));
        when(repository.findById(id)).thenReturn(Optional.of(vendor));
    }

    @Test
    void adminCanApproveVendor() {
        VendorStatusRequest request = new VendorStatusRequest();
        request.status = VendorStatus.APPROVED;
        assertEquals(VendorStatus.APPROVED, service.updateVendorStatus(id, request).status);
        verify(repository).save(vendor);
    }

    @Test
    void adminCanBlockVendor() {
        VendorStatusRequest request = new VendorStatusRequest();
        request.status = VendorStatus.BLOCKED;
        assertEquals(VendorStatus.BLOCKED, service.updateVendorStatus(id, request).status);
        verify(repository).save(vendor);
    }

    @Test
    void pendingIsNotAnAdminDecision() {
        VendorStatusRequest request = new VendorStatusRequest();
        request.status = VendorStatus.PENDING;
        assertThrows(ResponseStatusException.class, () -> service.updateVendorStatus(id, request));
        verify(repository, never()).save(vendor);
    }
}
