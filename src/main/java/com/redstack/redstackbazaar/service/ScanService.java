package com.redstack.redstackbazaar.service;


import com.redstack.redstackbazaar.dto.ScanResponse;
import com.redstack.redstackbazaar.dto.ScanUpdateRequest;
import com.redstack.redstackbazaar.model.Product;
import com.redstack.redstackbazaar.model.ScanRecord;
import com.redstack.redstackbazaar.repository.ProductRepository;
import com.redstack.redstackbazaar.repository.ScanRepository;
import com.redstack.redstackbazaar.scanner.SequenceDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ScanService {
    private static final Logger log = LoggerFactory.getLogger(ScanService.class);
    private final ScanRepository scans;
    private final ProductRepository products;
    private final UserService users;
    private final SequenceDecoder decoder;

    public ScanService(ScanRepository scans, ProductRepository products,
                       UserService users, SequenceDecoder decoder) {
        this.scans = scans;
        this.products = products;
        this.users = users;
        this.decoder = decoder;
    }

    @Transactional
    public ScanResponse scan(UUID productId, String sequence,
                             String sourceIp, String email) {
        Product product = products.findById(productId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        List<Integer> boxes = decoder.decode(sequence);
        int units = sum(boxes);
        product.setStock(Math.addExact(product.getStock(), units));
        products.save(product);
        ScanRecord record = new ScanRecord();
        record.setProduct(product);
        record.setUser(users.findUserByEmail(email));
        record.setTimestamp(LocalDateTime.now());
        record.setSourceIp(sourceIp);
        record.setInput(sequence);
        record.setOutput(encode(boxes));
        record.setUnitsAdded(units);
        record.setStockNow(product.getStock());
        record = scans.save(record);
        log.info("Scan saved: {} product {} units {}", record.getId(), productId, units);
        return toResponse(record);
    }

    @Transactional(readOnly = true)
    public List<ScanResponse> getScans() {
        return scans.findAllByOrderByTimestampDesc().stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ScanResponse getScan(UUID id) {
        return toResponse(findScan(id));
    }

    @Transactional
    public ScanResponse updateScan(UUID id, ScanUpdateRequest request, String email) {
        ScanRecord record = findScan(id);
        List<Integer> boxes = decoder.decode(request.sequence);
        int units = sum(boxes);
        Product product = record.getProduct();
        int stock = Math.addExact(product.getStock(), units - record.getUnitsAdded());
        if (stock < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Correction would make stock negative");
        }
        product.setStock(stock);
        products.save(product);
        record.setInput(request.sequence);
        record.setOutput(encode(boxes));
        record.setUnitsAdded(units);
        record.setStockNow(stock);
        log.info("Scan {} corrected by {}", id, email);
        return toResponse(scans.save(record));
    }

    @Transactional
    public void clearHistory(String email) {
        scans.deleteAllInBatch();
        log.warn("Scan history cleared by {}", email);
    }

    private ScanRecord findScan(UUID id) {
        return scans.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Scan not found"));
    }

    private int sum(List<Integer> boxes) {
        return boxes.stream().reduce(0, Math::addExact);
    }

    private String encode(List<Integer> boxes) {
        return boxes.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private ScanResponse toResponse(ScanRecord record) {
        ScanResponse response = new ScanResponse();
        response.scanId = record.getId();
        response.productId = record.getProduct().getId();
        response.timestamp = record.getTimestamp();
        response.sourceIp = record.getSourceIp();
        response.input = record.getInput() == null ? "" : record.getInput();
        String output = record.getOutput();
        response.boxes = output == null || output.isEmpty() ? List.of() :
                Arrays.stream(output.split(",")).map(Integer::valueOf).toList();
        response.unitsAdded = record.getUnitsAdded();
        response.stockNow = record.getStockNow();
        response.scannedBy = record.getUser().getEmail();
        return response;
    }
}

