
package com.redstack.redstackbazaar.controller;

import com.redstack.redstackbazaar.dto.*;
import com.redstack.redstackbazaar.enums.Category;
import com.redstack.redstackbazaar.service.ProductService;
import com.redstack.redstackbazaar.service.CurrencyService;

import jakarta.validation.Valid;

import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.UUID;
import java.util.Set;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final CurrencyService currencyService;

    public ProductController(ProductService productService,
                             CurrencyService currencyService) {
        this.productService = productService;
        this.currencyService = currencyService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('VENDOR', 'ADMIN')")
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody ProductRequest request,
            Principal principal) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                productService.createProduct(
                        request, principal.getName()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('VENDOR', 'ADMIN')")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable UUID id,
            @Valid @RequestBody ProductRequest request,
            Principal principal) {

        return ResponseEntity.ok(
                productService.updateProduct(
                        id, request, principal.getName()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('VENDOR', 'ADMIN')")
    public ResponseEntity<ProductResponse> deleteProduct(
            @PathVariable UUID id,
            Principal principal) {

        return ResponseEntity.ok(
                productService.deleteProduct(
                        id, principal.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProduct(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "OMR") String currency) {

        ProductResponse response = productService.getProduct(id);
        currencyService.convert(response, currency);

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<Page<ProductResponse>> searchProducts(
            @RequestParam(required = false) Category category,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "price") String sort) {

        if (page < 0 || size < 1 || size > 100
                || !Set.of("price", "name", "stock").contains(sort)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid paging or sort");
        }

        Pageable pageable = PageRequest.of(
                page, size,
                Sort.by(sort).ascending().and(Sort.by("id")));

        return ResponseEntity.ok(
                productService.searchProducts(
                        category, q, minPrice, maxPrice, pageable));
    }
}
