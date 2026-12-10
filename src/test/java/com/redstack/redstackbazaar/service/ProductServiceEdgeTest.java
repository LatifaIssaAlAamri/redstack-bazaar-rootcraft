package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.ProductRequest;
import com.redstack.redstackbazaar.dto.ProductResponse;
import com.redstack.redstackbazaar.enums.Category;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.Product;
import com.redstack.redstackbazaar.model.VendorProfile;
import com.redstack.redstackbazaar.repository.ProductRepository;
import com.redstack.redstackbazaar.repository.UserRepository;
import com.redstack.redstackbazaar.repository.VendorRepository;
import com.redstack.redstackbazaar.rule.CategoryRuleRegistry;
import com.redstack.redstackbazaar.rule.ClothesRule;
import com.redstack.redstackbazaar.rule.ElectronicsRule;
import com.redstack.redstackbazaar.rule.FurnitureRule;
import com.redstack.redstackbazaar.rule.ToysRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductServiceEdgeTest {

    private ProductRepository products;
    private UserRepository users;
    private VendorRepository vendors;
    private ProductService service;

    private AppUser admin;
    private AppUser vendorUser;
    private VendorProfile vendor;

    @BeforeEach
    void setUp() {
        products = mock(ProductRepository.class);
        users = mock(UserRepository.class);
        vendors = mock(VendorRepository.class);
        service = new ProductService(products, users, vendors,
                new CategoryRuleRegistry(List.of(
                        new ClothesRule(), new ElectronicsRule(),
                        new FurnitureRule(), new ToysRule())));

        admin = user("Admin", "admin@example.com", Role.ADMIN);
        vendorUser = user("Vendor", "vendor@example.com", Role.VENDOR);
        vendor = new VendorProfile("Shop", vendorUser);
        ReflectionTestUtils.setField(vendor, "id", UUID.randomUUID());
        vendor.setStatus(VendorStatus.APPROVED);

        when(users.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));
        when(users.findByEmail(vendorUser.getEmail())).thenReturn(Optional.of(vendorUser));
        when(vendors.findByUserId(vendorUser.getId())).thenReturn(Optional.of(vendor));
        when(products.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void searchRejectsNegativeMinimumPrice() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.searchProducts(null, null, new BigDecimal("-1"),
                        null, PageRequest.of(0, 10)));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void searchRejectsMinimumGreaterThanMaximum() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.searchProducts(null, null, new BigDecimal("50"),
                        new BigDecimal("10"), PageRequest.of(0, 10)));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void searchAcceptsValidRange() {
        when(products.searchProducts(any(), any(), any(), any(), any()))
                .thenReturn(Page.empty());

        assertEquals(0L, service.searchProducts(null, null,
                new BigDecimal("1"), new BigDecimal("10"),
                PageRequest.of(0, 10)).getTotalElements());
    }

    @Test
    void adminMustProvideVendorId() {
        ProductRequest request = toyRequest();

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.createProduct(request, admin.getEmail()));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(products, never()).save(any());
    }

    @Test
    void adminCreatesProductForApprovedVendor() {
        when(vendors.findById(vendor.getId())).thenReturn(Optional.of(vendor));
        ProductRequest request = toyRequest();
        request.vendorId = vendor.getId();

        ProductResponse response = service.createProduct(request, admin.getEmail());

        assertEquals(vendor.getId(), response.vendorId);
        assertEquals("Toy", response.name);
        verify(products).save(any(Product.class));
    }

    @Test
    void adminCannotCreateProductForPendingVendor() {
        vendor.setStatus(VendorStatus.PENDING);
        when(vendors.findById(vendor.getId())).thenReturn(Optional.of(vendor));
        ProductRequest request = toyRequest();
        request.vendorId = vendor.getId();

        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class,
                        () -> service.createProduct(request, admin.getEmail()))
                        .getStatusCode());
        verify(products, never()).save(any());
    }

    @Test
    void adminCannotCreateProductForUnknownVendor() {
        UUID missing = UUID.randomUUID();
        when(vendors.findById(missing)).thenReturn(Optional.empty());
        ProductRequest request = toyRequest();
        request.vendorId = missing;

        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class,
                        () -> service.createProduct(request, admin.getEmail()))
                        .getStatusCode());
    }

    @Test
    void customersCannotCreateProducts() {
        AppUser customer = user("Customer", "customer@example.com", Role.CUSTOMER);
        when(users.findByEmail(customer.getEmail())).thenReturn(Optional.of(customer));

        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class,
                        () -> service.createProduct(toyRequest(), customer.getEmail()))
                        .getStatusCode());
        verify(products, never()).save(any());
    }

    @Test
    void disabledVendorCannotCreateProducts() {
        vendorUser.setEnabled(false);

        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class,
                        () -> service.createProduct(toyRequest(), vendorUser.getEmail()))
                        .getStatusCode());
        verify(products, never()).save(any());
    }

    @Test
    void categoryRuleIsAppliedOnCreate() {
        ProductRequest request = toyRequest();
        request.minAge = 21;

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> service.createProduct(request, vendorUser.getEmail()))
                        .getStatusCode());
        verify(products, never()).save(any());
    }

    private ProductRequest toyRequest() {
        ProductRequest request = new ProductRequest();
        request.name = "Toy";
        request.price = BigDecimal.TEN;
        request.stock = 3;
        request.category = Category.TOYS;
        request.minAge = 6;
        return request;
    }

    private AppUser user(String name, String email, Role role) {
        AppUser user = new AppUser(name, email, "hash", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
