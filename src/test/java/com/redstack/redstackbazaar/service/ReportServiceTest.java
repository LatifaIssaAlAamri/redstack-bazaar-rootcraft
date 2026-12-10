package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.CategoryRevenueResponse;
import com.redstack.redstackbazaar.dto.LowStockResponse;
import com.redstack.redstackbazaar.dto.ProductSalesResponse;
import com.redstack.redstackbazaar.dto.VendorRevenueResponse;
import com.redstack.redstackbazaar.enums.Category;
import com.redstack.redstackbazaar.enums.OrderStatus;
import com.redstack.redstackbazaar.repository.ReportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class ReportServiceTest {

    private ReportRepository reportRepository;

    private ReportService reportService;

    private final List<OrderStatus> salesStatuses =
            List.of(
                    OrderStatus.PAID,
                    OrderStatus.SHIPPED,
                    OrderStatus.DELIVERED
            );

    @BeforeEach
    void setUp() {

        reportRepository = mock(ReportRepository.class);

        reportService = new ReportService(reportRepository);
    }

    @Test
    void shouldReturnTopSellingProducts() {

        ProductSalesResponse product =
                new ProductSalesResponse(
                        UUID.randomUUID(),
                        "Laptop",
                        25L
                );

        when(reportRepository.findTopSellingProducts(
                salesStatuses,
                PageRequest.of(0, 5)
        )).thenReturn(List.of(product));

        List<ProductSalesResponse> result =
                reportService.getTopSellingProducts();

        assertEquals(1, result.size());

        assertEquals(
                "Laptop",
                result.get(0).productName
        );

        assertEquals(
                25L,
                result.get(0).totalQuantitySold
        );

        verify(reportRepository).findTopSellingProducts(
                salesStatuses,
                PageRequest.of(0, 5)
        );
    }

    @Test
    void shouldReturnVendorRevenue() {

        VendorRevenueResponse vendor =
                new VendorRevenueResponse(
                        UUID.randomUUID(),
                        "Ahmed Electronics",
                        new BigDecimal("2500.000")
                );

        when(reportRepository.findRevenueByVendor(
                salesStatuses
        )).thenReturn(List.of(vendor));

        List<VendorRevenueResponse> result =
                reportService.getVendorRevenue();

        assertEquals(1, result.size());

        assertEquals(
                "Ahmed Electronics",
                result.get(0).shopName
        );

        assertEquals(
                new BigDecimal("2500.000"),
                result.get(0).revenue
        );

        verify(reportRepository).findRevenueByVendor(
                salesStatuses
        );
    }

    @Test
    void shouldReturnCategoryRevenue() {

        CategoryRevenueResponse category =
                new CategoryRevenueResponse(
                        Category.ELECTRONICS,
                        new BigDecimal("1500.000")
                );

        when(reportRepository.findRevenueByCategory(
                salesStatuses
        )).thenReturn(List.of(category));

        List<CategoryRevenueResponse> result =
                reportService.getCategoryRevenue();

        assertEquals(1, result.size());

        assertEquals(
                Category.ELECTRONICS,
                result.get(0).category
        );

        assertEquals(
                new BigDecimal("1500.000"),
                result.get(0).revenue
        );

        verify(reportRepository).findRevenueByCategory(
                salesStatuses
        );
    }

    @Test
    void shouldReturnLowStockProducts() {

        LowStockResponse product =
                new LowStockResponse(
                        UUID.randomUUID(),
                        "Laptop",
                        3
                );

        when(reportRepository.findLowStockProducts(5))
                .thenReturn(List.of(product));

        List<LowStockResponse> result =
                reportService.getLowStockProducts();

        assertEquals(1, result.size());

        assertEquals(
                "Laptop",
                result.get(0).productName
        );

        assertEquals(
                3,
                result.get(0).stock
        );

        verify(reportRepository).findLowStockProducts(5);
    }

    @Test
    void shouldReturnEmptyReportWhenNoProductsSold() {

        when(reportRepository.findTopSellingProducts(
                salesStatuses,
                PageRequest.of(0, 5)
        )).thenReturn(List.of());

        List<ProductSalesResponse> result =
                reportService.getTopSellingProducts();

        assertTrue(result.isEmpty());
    }
}