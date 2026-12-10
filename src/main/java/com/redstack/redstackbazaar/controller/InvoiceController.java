package com.redstack.redstackbazaar.controller;

import com.redstack.redstackbazaar.dto.InvoiceResponse;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.service.InvoiceService;
import com.redstack.redstackbazaar.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/invoices")
@PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
public class InvoiceController {

    private final InvoiceService invoiceService;

    private final UserService userService;

    public InvoiceController(
            InvoiceService invoiceService,
            UserService userService
    ) {

        this.invoiceService = invoiceService;
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<List<InvoiceResponse>> getInvoices(
            Principal principal
    ) {

        AppUser user = userService.findUserByEmail(
                principal.getName()
        );

        return ResponseEntity.ok(
                invoiceService.getInvoices(user)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceResponse> getInvoice(
            @PathVariable UUID id,
            Principal principal
    ) {

        AppUser user = userService.findUserByEmail(
                principal.getName()
        );

        return ResponseEntity.ok(
                invoiceService.getInvoice(id, user)
        );
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<InvoiceResponse> getInvoiceByOrder(
            @PathVariable UUID orderId,
            Principal principal
    ) {

        AppUser user = userService.findUserByEmail(
                principal.getName()
        );

        return ResponseEntity.ok(
                invoiceService.getInvoiceByOrder(orderId, user)
        );
    }
}