package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.model.CustomerOrder;
import java.math.BigDecimal;

/** F11 implementation must save the invoice in the caller's transaction. */
public interface OrderInvoiceGateway {
    BigDecimal createInvoice(CustomerOrder order);
}
