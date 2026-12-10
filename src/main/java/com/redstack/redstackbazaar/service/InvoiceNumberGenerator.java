package com.redstack.redstackbazaar.service;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

import java.time.Year;

@Service
public class InvoiceNumberGenerator {

    private final EntityManager entityManager;

    public InvoiceNumberGenerator(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public String generate() {

        Number sequence = (Number) entityManager
                .createNativeQuery(
                        "SELECT invoice_seq.NEXTVAL FROM dual"
                )
                .getSingleResult();

        return String.format(
                "INV-%d-%06d",
                Year.now().getValue(),
                sequence.longValue()
        );
    }
}