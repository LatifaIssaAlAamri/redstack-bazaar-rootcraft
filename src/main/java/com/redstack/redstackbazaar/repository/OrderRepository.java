package com.redstack.redstackbazaar.repository;

import com.redstack.redstackbazaar.model.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface OrderRepository
        extends JpaRepository<CustomerOrder, UUID> {

    @Query("SELECT o FROM CustomerOrder o " +
            "WHERE o.customer.id = :customerId")
    List<CustomerOrder> findByCustomerId(
            @Param("customerId") UUID customerId);

    @Query("SELECT DISTINCT o FROM CustomerOrder o JOIN o.items i " +
            "WHERE i.product.vendor.user.id = :userId")
    List<CustomerOrder> findByVendorUserId(
            @Param("userId") UUID userId);
}