package com.redstack.redstackbazaar.repository;

import com.redstack.redstackbazaar.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository
        extends JpaRepository<Invoice, UUID> {

    @Query("SELECT i FROM Invoice i " +
            "WHERE i.invoiceNumber = :invoiceNumber")
    Optional<Invoice> findByInvoiceNumber(
            @Param("invoiceNumber") String invoiceNumber
    );

    @Query("SELECT i FROM Invoice i " +
            "WHERE i.order.id = :orderId")
    Optional<Invoice> findByOrderId(
            @Param("orderId") UUID orderId
    );

    @Query("SELECT i FROM Invoice i " +
            "WHERE i.order.customer.id = :customerId")
    List<Invoice> findByCustomerId(
            @Param("customerId") UUID customerId
    );
}