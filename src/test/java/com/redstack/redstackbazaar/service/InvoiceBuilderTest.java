package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.model.Invoice;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class InvoiceBuilderTest {

    @Test
    void shouldCalculateInvoiceWithFees() {

        Invoice invoice = new InvoiceBuilder()
                .invoiceNumber("INV-2026-000001")
                .subtotal(new BigDecimal("100.000"))
                .fees(new BigDecimal("5.000"))
                .build();

        assertEquals(
                new BigDecimal("100.000"),
                invoice.getSubtotal()
        );

        assertEquals(
                new BigDecimal("5.000"),
                invoice.getFees()
        );

        assertEquals(
                new BigDecimal("5.250"),
                invoice.getVat()
        );

        assertEquals(
                new BigDecimal("110.250"),
                invoice.getTotal()
        );
    }

    @Test
    void shouldCalculateInvoiceWithoutFees() {

        Invoice invoice = new InvoiceBuilder()
                .invoiceNumber("INV-2026-000002")
                .subtotal(new BigDecimal("100.000"))
                .fees(BigDecimal.ZERO)
                .build();

        assertEquals(
                new BigDecimal("0.000"),
                invoice.getFees()
        );

        assertEquals(
                new BigDecimal("5.000"),
                invoice.getVat()
        );

        assertEquals(
                new BigDecimal("105.000"),
                invoice.getTotal()
        );
    }

    @Test
    void shouldRoundVatToThreeDecimalPlaces() {

        Invoice invoice = new InvoiceBuilder()
                .invoiceNumber("INV-2026-000003")
                .subtotal(new BigDecimal("10.111"))
                .fees(BigDecimal.ZERO)
                .build();

        assertEquals(
                new BigDecimal("0.506"),
                invoice.getVat()
        );

        assertEquals(
                new BigDecimal("10.617"),
                invoice.getTotal()
        );
    }

    @Test
    void shouldSetInvoiceNumberAndIssuedAt() {

        Invoice invoice = new InvoiceBuilder()
                .invoiceNumber("INV-2026-000004")
                .subtotal(new BigDecimal("20.000"))
                .fees(BigDecimal.ZERO)
                .build();

        assertEquals(
                "INV-2026-000004",
                invoice.getInvoiceNumber()
        );

        assertNotNull(invoice.getIssuedAt());
    }
}
