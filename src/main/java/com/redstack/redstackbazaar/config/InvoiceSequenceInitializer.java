package com.redstack.redstackbazaar.config;

import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class InvoiceSequenceInitializer implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(InvoiceSequenceInitializer.class);

    private final EntityManager entityManager;

    public InvoiceSequenceInitializer(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void run(String... args) {

        Number count = (Number) entityManager
                .createNativeQuery(
                        "SELECT COUNT(*) FROM USER_SEQUENCES " +
                                "WHERE SEQUENCE_NAME = 'INVOICE_SEQ'"
                )
                .getSingleResult();

        if (count.longValue() == 0) {

            entityManager.createNativeQuery(
                    "CREATE SEQUENCE invoice_seq " +
                            "START WITH 1 INCREMENT BY 1 NOCYCLE"
            ).executeUpdate();

            log.info("Invoice sequence created successfully");

        } else {

            log.info("Invoice sequence already exists");
        }
    }
}