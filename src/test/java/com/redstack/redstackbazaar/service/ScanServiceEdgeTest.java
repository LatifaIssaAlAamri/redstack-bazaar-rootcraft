package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.ScanResponse;
import com.redstack.redstackbazaar.dto.ScanUpdateRequest;
import com.redstack.redstackbazaar.model.AppUser;
import com.redstack.redstackbazaar.model.Product;
import com.redstack.redstackbazaar.model.ScanRecord;
import com.redstack.redstackbazaar.repository.ProductRepository;
import com.redstack.redstackbazaar.repository.ScanRepository;
import com.redstack.redstackbazaar.scanner.BarcodeSequenceDecoder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ScanServiceEdgeTest {

    private ScanRepository scans;
    private ProductRepository products;
    private UserService users;
    private ScanService service;

    private Product product;
    private AppUser staff;

    @BeforeEach
    void setUp() {
        scans = mock(ScanRepository.class);
        products = mock(ProductRepository.class);
        users = mock(UserService.class);
        service = new ScanService(scans, products, users, new BarcodeSequenceDecoder());

        product = new Product();
        ReflectionTestUtils.setField(product, "id", UUID.randomUUID());
        product.setName("Earbuds");
        product.setStock(4);

        staff = new AppUser("Staff", "staff@example.com", "hash",
                com.redstack.redstackbazaar.enums.Role.STAFF);

        when(users.findUserByEmail(staff.getEmail())).thenReturn(staff);
    }

    @Test
    void scanOfMissingProductReturns404() {
        UUID missing = UUID.randomUUID();
        when(products.findById(missing)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.scan(missing, "abbcc", "127.0.0.1", staff.getEmail()));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(products, never()).save(any());
        verify(scans, never()).save(any());
    }

    @Test
    void scanWithInvalidSequenceIsRejected() {
        when(products.findById(product.getId())).thenReturn(Optional.of(product));

        assertThrows(IllegalArgumentException.class,
                () -> service.scan(product.getId(), "AB", "127.0.0.1", staff.getEmail()));

        assertEquals(4, product.getStock());
        verify(products, never()).save(any());
    }

    @Test
    void correctingScanRecomputesStockAndFields() {
        ScanRecord record = record(product, staff, "ab", "2", 2, 4);
        when(scans.findById(record.getId())).thenReturn(Optional.of(record));
        when(scans.save(any(ScanRecord.class))).thenAnswer(i -> i.getArgument(0));

        ScanUpdateRequest request = new ScanUpdateRequest();
        request.sequence = "abbcc";

        ScanResponse response = service.updateScan(record.getId(), request, "admin@example.com");

        assertEquals(10, product.getStock());
        assertEquals(8, response.unitsAdded);
        assertEquals(10, response.stockNow);
        assertEquals(List.of(2, 6), response.boxes);
        assertEquals("abbcc", response.input);
        verify(products).save(product);
        verify(scans).save(record);
    }

    @Test
    void correctionThatWouldMakeStockNegativeIsRejected() {
        product.setStock(2);
        ScanRecord record = record(product, staff, "abbcc", "2,6", 5, 2);
        when(scans.findById(record.getId())).thenReturn(Optional.of(record));

        ScanUpdateRequest request = new ScanUpdateRequest();
        request.sequence = "aa";

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updateScan(record.getId(), request, "admin@example.com"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(2, product.getStock());
        verify(products, never()).save(any());
    }

    @Test
    void correctingMissingScanReturns404() {
        UUID missing = UUID.randomUUID();
        when(scans.findById(missing)).thenReturn(Optional.empty());
        ScanUpdateRequest request = new ScanUpdateRequest();
        request.sequence = "aa";

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updateScan(missing, request, "admin@example.com"));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void historyIsMappedNewestFirst() {
        ScanRecord first = record(product, staff, "aa", "1", 1, 5);
        ScanRecord second = record(product, staff, "abbcc", "2,6", 8, 13);
        when(scans.findAllByOrderByTimestampDesc()).thenReturn(List.of(second, first));

        List<ScanResponse> history = service.getScans();

        assertEquals(2, history.size());
        assertEquals(second.getId(), history.get(0).scanId);
        assertEquals(List.of(2, 6), history.get(0).boxes);
        assertEquals("abbcc", history.get(0).input);
        assertEquals("staff@example.com", history.get(0).scannedBy);
    }

    @Test
    void getScanOfMissingRecordReturns404() {
        UUID missing = UUID.randomUUID();
        when(scans.findById(missing)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class,
                        () -> service.getScan(missing)).getStatusCode());
    }

    @Test
    void clearingHistoryDeletesEveryRecord() {
        service.clearHistory("admin@example.com");

        verify(scans).deleteAllInBatch();
    }

    @Test
    void responseBoxesAreEmptyWhenRecordHasNoOutput() {
        ScanRecord record = record(product, staff, null, null, 0, 4);
        when(scans.findById(record.getId())).thenReturn(Optional.of(record));

        ScanResponse response = service.getScan(record.getId());

        assertTrue(response.boxes.isEmpty());
        assertEquals("", response.input);
    }

    private ScanRecord record(Product product, AppUser user, String input,
                              String output, int units, int stockNow) {
        ScanRecord record = new ScanRecord();
        ReflectionTestUtils.setField(record, "id", UUID.randomUUID());
        record.setProduct(product);
        record.setUser(user);
        record.setInput(input);
        record.setOutput(output);
        record.setUnitsAdded(units);
        record.setStockNow(stockNow);
        record.setTimestamp(LocalDateTime.now());
        record.setSourceIp("127.0.0.1");
        return record;
    }
}
