package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.InvoiceResponse;
import com.redstack.redstackbazaar.enums.Role;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.CustomerOrder;
import com.redstack.redstackbazaar.model.Invoice;
import com.redstack.redstackbazaar.model.OrderItem;
import com.redstack.redstackbazaar.repository.InvoiceRepository;
import com.redstack.redstackbazaar.rule.CategoryRuleRegistry;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;

    private final InvoiceNumberGenerator invoiceNumberGenerator;

    private final InvoiceFileWriter invoiceFileWriter;

    private final CategoryRuleRegistry rules;

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            InvoiceNumberGenerator invoiceNumberGenerator,
            InvoiceFileWriter invoiceFileWriter,
            CategoryRuleRegistry rules
    ) {

        this.invoiceRepository = invoiceRepository;
        this.invoiceNumberGenerator = invoiceNumberGenerator;
        this.invoiceFileWriter = invoiceFileWriter;
        this.rules = rules;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Invoice createFor(CustomerOrder order) {

        BigDecimal subtotal = order.getItems()
                .stream()
                .map(OrderItem::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal fees = order.getItems()
                .stream()
                .map(item -> rules
                        .getRule(item.getCategory())
                        .calculateFee(item.lineTotal()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Invoice invoice = new InvoiceBuilder()
                .invoiceNumber(invoiceNumberGenerator.generate())
                .subtotal(subtotal)
                .fees(fees)
                .build();

        invoice.setOrder(order);

        invoiceRepository.saveAndFlush(invoice);

        Path filePath = invoiceFileWriter.write(invoice);

        invoice.setFilePath(filePath.toString());

        return invoiceRepository.saveAndFlush(invoice);
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getInvoices(AppUser user) {

        if (user.getRole() == Role.ADMIN) {

            return invoiceRepository.findAll()
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        if (user.getRole() == Role.CUSTOMER) {

            return invoiceRepository
                    .findByCustomerId(user.getId())
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You cannot view invoices"
        );
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(UUID id, AppUser user) {

        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Invoice not found"
                ));

        checkAccess(invoice, user);

        return toResponse(invoice);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceByOrder(
            UUID orderId, AppUser user
    ) {

        Invoice invoice = invoiceRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Invoice not found"
                ));

        checkAccess(invoice, user);

        return toResponse(invoice);
    }

    private void checkAccess(Invoice invoice, AppUser user) {

        if (user.getRole() == Role.ADMIN) {
            return;
        }

        if (user.getRole() == Role.CUSTOMER &&
                invoice.getOrder().getCustomer().getId()
                        .equals(user.getId())) {

            return;
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You cannot view this invoice"
        );
    }

    private InvoiceResponse toResponse(Invoice invoice) {

        InvoiceResponse response = new InvoiceResponse();

        response.id = invoice.getId();
        response.orderId = invoice.getOrder().getId();
        response.invoiceNumber = invoice.getInvoiceNumber();
        response.subtotal = invoice.getSubtotal();
        response.fees = invoice.getFees();
        response.vat = invoice.getVat();
        response.total = invoice.getTotal();
        response.issuedAt = invoice.getIssuedAt();

        return response;
    }
}