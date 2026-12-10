package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.model.*;
import com.redstack.redstackbazaar.repository.*;
import com.redstack.redstackbazaar.scanner.BarcodeSequenceDecoder;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class ScanServiceTest {
    @Test void scanAddsStockAndSavesRecord() {
        ScanRepository scans = mock(ScanRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        UserService users = mock(UserService.class);
        UUID id = UUID.randomUUID();
        Product product = new Product();
        product.setStock(15);
        AppUser staff = new AppUser();
        staff.setEmail("staff@redstack.om");
        when(products.findById(id)).thenReturn(Optional.of(product));
        when(users.findUserByEmail(staff.getEmail())).thenReturn(staff);
        when(scans.save(any(ScanRecord.class))).thenAnswer(i -> i.getArgument(0));
        ScanService service = new ScanService(scans, products, users,
                new BarcodeSequenceDecoder());
        var response = service.scan(id, "abbcc", "127.0.0.1", staff.getEmail());
        assertEquals(23, product.getStock());
        assertEquals(8, response.unitsAdded);
        assertEquals(List.of(2,6), response.boxes);
        verify(scans).save(any(ScanRecord.class));
    }
}

