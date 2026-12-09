package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.ProductRequest;
import com.redstack.redstackbazaar.enums.*;
import com.redstack.redstackbazaar.model.*;
import com.redstack.redstackbazaar.repository.*;
import com.redstack.redstackbazaar.rule.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductServiceTest {
    private ProductRepository products;
    private UserRepository users;
    private VendorRepository vendors;
    private ProductService service;
    private AppUser user;
    private VendorProfile vendor;
    private ProductRequest request;

    @BeforeEach
    void setup() {
        products = mock(ProductRepository.class);
        users = mock(UserRepository.class);
        vendors = mock(VendorRepository.class);
        service = new ProductService(products, users, vendors,
                new CategoryRuleRegistry(List.of(new ClothesRule(), new ElectronicsRule(), new FurnitureRule(), new ToysRule())));
        user = new AppUser("Vendor", "vendor@example.com", "hash", Role.VENDOR);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        vendor = new VendorProfile("Shop", user);
        ReflectionTestUtils.setField(vendor, "id", UUID.randomUUID());
        vendor.setStatus(VendorStatus.APPROVED);
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(vendors.findByUserId(user.getId())).thenReturn(Optional.of(vendor));
        when(products.save(any(Product.class))).thenAnswer(call -> call.getArgument(0));
        request = new ProductRequest();
        request.name = "Toy";
        request.price = BigDecimal.TEN;
        request.stock = 3;
        request.category = Category.TOYS;
        request.minAge = 6;
    }

    @Test
    void approvedVendorCreatesOwnProduct() {
        assertEquals(vendor.getId(), service.createProduct(request, user.getEmail()).vendorId);
        verify(products).save(argThat(p -> p.getVendor() == vendor));
    }

    @Test
    void restrictedVendorsCannotCreate() {
        for (VendorStatus status : List.of(VendorStatus.PENDING, VendorStatus.BLOCKED)) {
            vendor.setStatus(status);
            assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                    () -> service.createProduct(request, user.getEmail())).getStatusCode());
        }
        verify(products, never()).save(any());
    }

    @Test
    void vendorCannotModifyOrDeleteAnotherVendorsProduct() {
        VendorProfile other = new VendorProfile();
        ReflectionTestUtils.setField(other, "id", UUID.randomUUID());
        Product product = new Product();
        product.setVendor(other);
        UUID id = UUID.randomUUID();
        when(products.findById(id)).thenReturn(Optional.of(product));
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> service.updateProduct(id, request, user.getEmail())).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> service.deleteProduct(id, user.getEmail())).getStatusCode());
        verify(products, never()).save(any());
        verify(products, never()).delete(any());
    }

    @Test
    void missingProductReturns404() {
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> service.getProduct(UUID.randomUUID())).getStatusCode());
    }
}
