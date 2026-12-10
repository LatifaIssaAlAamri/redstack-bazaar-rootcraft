package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.CategoryRevenueResponse;
import com.redstack.redstackbazaar.dto.LowStockResponse;
import com.redstack.redstackbazaar.dto.ProductSalesResponse;
import com.redstack.redstackbazaar.dto.VendorRevenueResponse;
import com.redstack.redstackbazaar.enums.OrderStatus;
import com.redstack.redstackbazaar.repository.ReportRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private static final Logger log =
            LoggerFactory.getLogger(ReportService.class);

    private static final List<OrderStatus> SALES_STATUSES =
            List.of(
                    OrderStatus.PAID,
                    OrderStatus.SHIPPED,
                    OrderStatus.DELIVERED
            );

    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {

        this.reportRepository = reportRepository;
    }

    public List<ProductSalesResponse> getTopSellingProducts() {

        log.info("Generating top 5 selling products report");

        return reportRepository.findTopSellingProducts(
                SALES_STATUSES,
                PageRequest.of(0, 5)
        );
    }

    public List<VendorRevenueResponse> getVendorRevenue() {

        log.info("Generating vendor revenue report");

        return reportRepository.findRevenueByVendor(
                SALES_STATUSES
        );
    }

    public List<CategoryRevenueResponse> getCategoryRevenue() {

        log.info("Generating category revenue report");

        return reportRepository.findRevenueByCategory(
                SALES_STATUSES
        );
    }

    public List<LowStockResponse> getLowStockProducts() {

        log.info("Generating low stock products report");

        return reportRepository.findLowStockProducts(5);
    }
}