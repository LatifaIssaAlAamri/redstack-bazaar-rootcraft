package com.redstack.redstackbazaar.config;

import com.redstack.redstackbazaar.repository.*;
import com.redstack.redstackbazaar.service.ScanService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
public class ScanDataInitializer {
    private final ScanRepository scans;
    private final ProductRepository products;
    private final ScanService service;
    public ScanDataInitializer(ScanRepository scans, ProductRepository products,
                               ScanService service) {
        this.scans = scans;
        this.products = products;
        this.service = service;
    }
    @Order(200)
    @EventListener(ApplicationReadyEvent.class)
    public void seedScans() {
        if (scans.count() != 0) return;
        products.findAll().stream().limit(2).forEach(product ->
                service.scan(product.getId(), "abbcc", "127.0.0.1",
                        "staff@redstack.om"));
    }
}

