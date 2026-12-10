package com.redstack.redstackbazaar.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class InvoiceResponse {

    public UUID id;

    public UUID orderId;

    public String invoiceNumber;

    public BigDecimal subtotal;

    public BigDecimal fees;

    public BigDecimal vat;

    public BigDecimal total;

    public LocalDateTime issuedAt;
}