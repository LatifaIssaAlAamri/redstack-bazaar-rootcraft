package com.redstack.redstackbazaar.config;

import com.redstack.redstackbazaar.dto.ProductRequest;
import com.redstack.redstackbazaar.enums.*;
import com.redstack.redstackbazaar.model.*;
import com.redstack.redstackbazaar.repository.*;
import com.redstack.redstackbazaar.service.ProductService;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.mockito.Mockito.*;

class ProductDataInitializerTest {
    @Test
    void createsFiveProductsPerCategory() {
        ProductRepository products = mock(ProductRepository.class);
        VendorRepository vendors = mock(VendorRepository.class);
        ProductService service = mock(ProductService.class);
        AppUser user = new AppUser("Vendor", "vendor@example.com", "hash", Role.VENDOR);
        VendorProfile vendor = new VendorProfile("Shop", user);
        vendor.setStatus(VendorStatus.APPROVED);
        when(vendors.findAll()).thenReturn(List.of(vendor));
        new ProductDataInitializer(products, service, vendors).seedProducts();
        for (Category category : Category.values()) {
            verify(service, times(5)).createProduct(argThat((ProductRequest r) -> r.category == category), eq(user.getEmail()));
        }
    }

    @Test
    void existingProductsAreNotDuplicated() {
        ProductRepository products = mock(ProductRepository.class);
        VendorRepository vendors = mock(VendorRepository.class);
        ProductService service = mock(ProductService.class);
        when(products.count()).thenReturn(20L);
        new ProductDataInitializer(products, service, vendors).seedProducts();
        verifyNoInteractions(service);
    }
}
