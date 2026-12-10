package com.redstack.redstackbazaar.config;

import com.redstack.redstackbazaar.dto.ProductRequest;
import com.redstack.redstackbazaar.enums.Category;
import com.redstack.redstackbazaar.repository.ProductRepository;
import com.redstack.redstackbazaar.service.ProductService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import com.redstack.redstackbazaar.model.VendorProfile;
import com.redstack.redstackbazaar.repository.VendorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Comparator;
import java.util.List;

@Component
public class ProductDataInitializer {

    private static final Logger log = LoggerFactory.getLogger(ProductDataInitializer.class);
    private final ProductRepository repository;
    private final VendorRepository vendorRepository;
    private final ProductService service;

    public ProductDataInitializer(ProductRepository repository,
                                  ProductService service, VendorRepository vendorRepository) {
        this.repository = repository;
        this.service = service;
        this.vendorRepository = vendorRepository;
    }

    @org.springframework.core.annotation.Order(10)
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seedProducts() {
        if (repository.count() != 0) {
            return;
        }
        List<VendorProfile> vendors = vendorRepository.findAll().stream()
                .filter(v -> v.getStatus() == VendorStatus.APPROVED
                        && v.getUser().isEnabled()
                        && v.getUser().getRole() == Role.VENDOR)
                .sorted(Comparator.comparing(v -> v.getUser().getEmail()))
                .toList();
        if (vendors.isEmpty()) {
            log.warn("Cannot seed demo products without an approved vendor");
            return;
        }
        String[][] names = {
                {"Cotton dishdasha", "Shirt", "Jacket", "Trousers", "Dress"},
                {"Earbuds", "Keyboard", "Mouse", "Speaker", "Monitor"},
                {"Coffee table", "Chair", "Desk", "Shelf", "Cabinet"},
                {"Lego blocks", "Puzzle", "Toy car", "Doll", "Board game"}
        };
        Category[] categories = Category.values();
        for (int c = 0; c < categories.length; c++) {
            for (int i = 0; i < 5; i++) {
                ProductRequest request = new ProductRequest();
                request.name = names[c][i];
                request.description = "Demo product";
                request.category = categories[c];
                request.price = BigDecimal.valueOf(5 + i * 3);
                request.stock = i == 0 ? 3 : 10;
                request.size = "L";
                request.warrantyMonths = 12;
                request.material = "Wood";
                request.minAge = 6;
                String email = vendors.get(Math.min(c, vendors.size() - 1)).getUser().getEmail();
                service.createProduct(request, email);
            }
        }
    }
}


