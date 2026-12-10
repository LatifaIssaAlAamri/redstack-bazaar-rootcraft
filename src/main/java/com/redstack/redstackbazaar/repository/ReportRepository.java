package com.redstack.redstackbazaar.repository;

import com.redstack.redstackbazaar.dto.CategoryRevenueResponse;
import com.redstack.redstackbazaar.dto.LowStockResponse;
import com.redstack.redstackbazaar.dto.ProductSalesResponse;
import com.redstack.redstackbazaar.dto.VendorRevenueResponse;
import com.redstack.redstackbazaar.enums.OrderStatus;
import com.redstack.redstackbazaar.model.OrderItem;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ReportRepository
        extends JpaRepository<OrderItem, UUID> {

    @Query("SELECT new com.redstack.redstackbazaar.dto.ProductSalesResponse(" +
            "i.product.id, i.product.name, SUM(i.quantity)) " +
            "FROM OrderItem i " +
            "WHERE i.order.status IN :statuses " +
            "GROUP BY i.product.id, i.product.name " +
            "ORDER BY SUM(i.quantity) DESC, i.product.id ASC")
    List<ProductSalesResponse> findTopSellingProducts(
            @Param("statuses") List<OrderStatus> statuses,
            Pageable pageable
    );

    @Query("SELECT new com.redstack.redstackbazaar.dto.VendorRevenueResponse(" +
            "i.product.vendor.id, i.product.vendor.shopName, " +
            "SUM(i.unitPrice * i.quantity)) " +
            "FROM OrderItem i " +
            "WHERE i.order.status IN :statuses " +
            "GROUP BY i.product.vendor.id, i.product.vendor.shopName " +
            "ORDER BY SUM(i.unitPrice * i.quantity) DESC")
    List<VendorRevenueResponse> findRevenueByVendor(
            @Param("statuses") List<OrderStatus> statuses
    );

    @Query("SELECT new com.redstack.redstackbazaar.dto.CategoryRevenueResponse(" +
            "i.category, SUM(i.unitPrice * i.quantity)) " +
            "FROM OrderItem i " +
            "WHERE i.order.status IN :statuses " +
            "GROUP BY i.category " +
            "ORDER BY SUM(i.unitPrice * i.quantity) DESC")
    List<CategoryRevenueResponse> findRevenueByCategory(
            @Param("statuses") List<OrderStatus> statuses
    );

    @Query("SELECT new com.redstack.redstackbazaar.dto.LowStockResponse(" +
            "p.id, p.name, p.stock) " +
            "FROM Product p " +
            "WHERE p.stock < :threshold " +
            "ORDER BY p.stock ASC")
    List<LowStockResponse> findLowStockProducts(
            @Param("threshold") int threshold
    );
}