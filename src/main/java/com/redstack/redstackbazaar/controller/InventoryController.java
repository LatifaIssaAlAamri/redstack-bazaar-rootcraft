package com.redstack.redstackbazaar.controller;

import com.redstack.redstackbazaar.dto.*;
import com.redstack.redstackbazaar.service.ScanService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api/inventory/scans")
public class InventoryController {
    private final ScanService service;
    public InventoryController(ScanService service) { this.service = service; }

    @PostMapping
    @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
    public ResponseEntity<ScanResponse> scan(@Valid @RequestBody ScanRequest request,
                                             HttpServletRequest http, Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.scan(
                request.productId, request.sequence, http.getRemoteAddr(),
                principal.getName()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
    public ResponseEntity<List<ScanResponse>> getScans() {
        return ResponseEntity.ok(service.getScans());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
    public ResponseEntity<ScanResponse> getScan(@PathVariable UUID id) {
        return ResponseEntity.ok(service.getScan(id));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ScanResponse> update(@PathVariable UUID id,
                                               @Valid @RequestBody ScanUpdateRequest request, Principal principal) {
        return ResponseEntity.ok(service.updateScan(id, request, principal.getName()));
    }

    @DeleteMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> clear(Principal principal) {
        service.clearHistory(principal.getName());
        return ResponseEntity.noContent().build();
    }
}

