package com.redstack.redstackbazaar.controller;

import com.redstack.redstackbazaar.dto.CategoryRevenueResponse;
import com.redstack.redstackbazaar.dto.LowStockResponse;
import com.redstack.redstackbazaar.dto.ProductSalesResponse;
import com.redstack.redstackbazaar.dto.VendorRevenueResponse;
import com.redstack.redstackbazaar.service.ReportService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {

        this.reportService = reportService;
    }

    @GetMapping("/top-products")
    public ResponseEntity<List<ProductSalesResponse>>
    getTopSellingProducts() {

        return ResponseEntity.ok(
                reportService.getTopSellingProducts()
        );
    }

    @GetMapping("/vendor-revenue")
    public ResponseEntity<List<VendorRevenueResponse>>
    getVendorRevenue() {

        return ResponseEntity.ok(
                reportService.getVendorRevenue()
        );
    }

    @GetMapping("/category-revenue")
    public ResponseEntity<List<CategoryRevenueResponse>>
    getCategoryRevenue() {

        return ResponseEntity.ok(
                reportService.getCategoryRevenue()
        );
    }

    @GetMapping("/low-stock")
    public ResponseEntity<List<LowStockResponse>>
    getLowStockProducts() {

        return ResponseEntity.ok(
                reportService.getLowStockProducts()
        );
    }
}