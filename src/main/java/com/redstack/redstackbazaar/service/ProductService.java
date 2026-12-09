
package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.ProductRequest;
import com.redstack.redstackbazaar.dto.ProductResponse;
import com.redstack.redstackbazaar.enums.Category;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.enums.VendorStatus;
import com.redstack.redstackbazaar.model.*;
import com.redstack.redstackbazaar.repository.*;
import com.redstack.redstackbazaar.rule.CategoryRuleRegistry;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final VendorRepository vendorRepository;
    private final CategoryRuleRegistry rules;

    public ProductService(ProductRepository productRepository,
                          UserRepository userRepository,
                          VendorRepository vendorRepository,
                          CategoryRuleRegistry rules) {

        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.vendorRepository = vendorRepository;
        this.rules = rules;
    }

    private AppUser findUser(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "User not found"));
    }

    private VendorProfile approvedVendor(String email) {

        AppUser user = findUser(email);

        VendorProfile vendor = vendorRepository
                .findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Vendor required"));

        if (user.getRole() != Role.VENDOR
                || !user.isEnabled()
                || vendor.getStatus() != VendorStatus.APPROVED) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Approved vendor required");
        }

        return vendor;
    }

    private VendorProfile findApprovedVendor(UUID vendorId) {

        VendorProfile vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Vendor not found"));

        if (vendor.getStatus() != VendorStatus.APPROVED
                || !vendor.getUser().isEnabled()
                || vendor.getUser().getRole() != Role.VENDOR) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vendor must be approved and enabled");
        }

        return vendor;
    }

    private Product findProduct(UUID id) {

        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product not found"));
    }

    private void checkOwner(Product product, VendorProfile vendor) {

        if (!product.getVendor().getId().equals(vendor.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not own this product");
        }
    }

    @Transactional
    public ProductResponse createProduct(
            ProductRequest request, String email) {

        AppUser user = findUser(email);

        if (!user.isEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "User is disabled");
        }

        VendorProfile vendor;

        if (user.getRole() == Role.ADMIN) {

            if (request.vendorId == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "vendorId is required for admin");
            }

            vendor = findApprovedVendor(request.vendorId);

        } else if (user.getRole() == Role.VENDOR) {

            vendor = approvedVendor(email);

        } else {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only vendors and admins can create products");
        }

        Product product = new Product();
        product.setVendor(vendor);

        applyRequest(product, request);

        return toResponse(
                productRepository.save(product),
                "Product created");
    }

    @Transactional
    public ProductResponse updateProduct(
            UUID id, ProductRequest request, String email) {

        AppUser user = findUser(email);

        if (!user.isEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "User is disabled");
        }

        Product product = findProduct(id);

        if (user.getRole() == Role.VENDOR) {

            VendorProfile vendor = approvedVendor(email);
            checkOwner(product, vendor);

        } else if (user.getRole() != Role.ADMIN) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only vendors and admins can update products");
        }

        applyRequest(product, request);

        return toResponse(
                productRepository.save(product),
                "Product updated");
    }

    @Transactional
    public ProductResponse deleteProduct(UUID id, String email) {

        AppUser user = findUser(email);

        if (!user.isEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "User is disabled");
        }

        Product product = findProduct(id);

        if (user.getRole() == Role.VENDOR) {

            VendorProfile vendor = approvedVendor(email);
            checkOwner(product, vendor);

        } else if (user.getRole() != Role.ADMIN) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only vendors and admins can delete products");
        }

        ProductResponse response =
                toResponse(product, "Product deleted");

        productRepository.delete(product);

        return response;
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(UUID id) {

        return toResponse(findProduct(id), "Product exists");
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> searchProducts(
            Category category,
            String q,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable) {

        if ((minPrice != null && minPrice.signum() < 0)
                || (maxPrice != null && maxPrice.signum() < 0)
                || (minPrice != null && maxPrice != null
                && minPrice.compareTo(maxPrice) > 0)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid price range");
        }

        return productRepository.searchProducts(
                        category, q, minPrice, maxPrice, pageable)
                .map(p -> toResponse(p, "Product exists"));
    }

    private void applyRequest(
            Product product, ProductRequest request) {

        rules.getRule(request.category).validate(request);

        product.setName(request.name);
        product.setDescription(request.description);
        product.setPrice(request.price);
        product.setStock(request.stock);
        product.setCategory(request.category);

        product.setSize(
                request.category == Category.CLOTHES
                        ? request.size : null);

        product.setWarrantyMonths(
                request.category == Category.ELECTRONICS
                        ? request.warrantyMonths : null);

        product.setMaterial(
                request.category == Category.FURNITURE
                        ? request.material : null);

        product.setMinAge(
                request.category == Category.TOYS
                        ? request.minAge : null);
    }

    private ProductResponse toResponse(
            Product product, String message) {

        ProductResponse response = new ProductResponse();

        response.productId = product.getId();
        response.vendorId = product.getVendor().getId();
        response.name = product.getName();
        response.description = product.getDescription();
        response.price = product.getPrice();
        response.stock = product.getStock();
        response.category = product.getCategory();
        response.size = product.getSize();
        response.warrantyMonths = product.getWarrantyMonths();
        response.material = product.getMaterial();
        response.minAge = product.getMinAge();
        response.currency = "OMR";
        response.convertedPrice = product.getPrice();
        response.message = message;

        return response;
    }
}
