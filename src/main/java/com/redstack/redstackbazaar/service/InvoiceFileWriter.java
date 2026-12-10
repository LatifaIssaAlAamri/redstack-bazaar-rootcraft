package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.model.Invoice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

@Service
public class InvoiceFileWriter {

    private static final Logger log =
            LoggerFactory.getLogger(InvoiceFileWriter.class);

    public Path write(Invoice invoice) {

        Path directory = Path.of("invoices");

        Path filePath = directory.resolve(
                invoice.getInvoiceNumber() + ".txt"
        );

        String content =
                "================================\n" +
                        "       REDSTACK BAZAAR\n" +
                        "================================\n" +
                        "Invoice Number: " + invoice.getInvoiceNumber() + "\n" +
                        "Issued At: " + invoice.getIssuedAt() + "\n" +
                        "--------------------------------\n" +
                        "Subtotal: " + invoice.getSubtotal() + " OMR\n" +
                        "Category Fees: " + invoice.getFees() + " OMR\n" +
                        "VAT (5%): " + invoice.getVat() + " OMR\n" +
                        "--------------------------------\n" +
                        "Total: " + invoice.getTotal() + " OMR\n" +
                        "================================\n" +
                        "Thank you for shopping with us!\n";

        try {

            Files.createDirectories(directory);

            Files.writeString(
                    filePath,
                    content,
                    StandardOpenOption.CREATE_NEW
            );

            log.info("Invoice file created: {}", filePath);

            return filePath;

        } catch (IOException e) {

            log.error("Failed to write invoice: {}",
                    invoice.getInvoiceNumber(), e);

            throw new IllegalStateException(
                    "Failed to write invoice file", e
            );
        }
    }
}