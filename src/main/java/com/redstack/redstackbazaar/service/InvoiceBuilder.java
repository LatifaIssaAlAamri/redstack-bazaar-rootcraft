package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.model.Invoice;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class InvoiceBuilder {

    private static final BigDecimal VAT_RATE =
            new BigDecimal("0.05");

    private String invoiceNumber;

    private BigDecimal subtotal = BigDecimal.ZERO;

    private BigDecimal fees = BigDecimal.ZERO;

    public InvoiceBuilder invoiceNumber(String invoiceNumber) {

        this.invoiceNumber = invoiceNumber;

        return this;
    }

    public InvoiceBuilder subtotal(BigDecimal subtotal) {

        this.subtotal = subtotal;

        return this;
    }

    public InvoiceBuilder fees(BigDecimal fees) {

        this.fees = fees;

        return this;
    }

    public Invoice build() {

        BigDecimal roundedSubtotal =
                subtotal.setScale(3, RoundingMode.HALF_UP);

        BigDecimal roundedFees =
                fees.setScale(3, RoundingMode.HALF_UP);

        BigDecimal amountBeforeVat =
                roundedSubtotal.add(roundedFees);

        BigDecimal vat = amountBeforeVat
                .multiply(VAT_RATE)
                .setScale(3, RoundingMode.HALF_UP);

        BigDecimal total = amountBeforeVat.add(vat);

        Invoice invoice = new Invoice();

        invoice.setInvoiceNumber(invoiceNumber);
        invoice.setSubtotal(roundedSubtotal);
        invoice.setFees(roundedFees);
        invoice.setVat(vat);
        invoice.setTotal(total);
        invoice.setIssuedAt(LocalDateTime.now());

        return invoice;
    }
}