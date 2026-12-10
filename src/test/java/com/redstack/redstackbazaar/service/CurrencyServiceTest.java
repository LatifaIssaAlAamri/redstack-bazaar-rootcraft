package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.ProductResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CurrencyServiceTest {

    private final CurrencyService service = new CurrencyService();

    @Test
    void omrIsANoOpConversion() {
        ProductResponse response = product("10.500");

        service.convert(response, "OMR");

        assertEquals("OMR", response.currency);
        assertEquals(new BigDecimal("10.500"), response.convertedPrice);
    }

    @Test
    void currencyCodeIsNormalisedToUpperCase() {
        ProductResponse response = product("2.000");

        service.convert(response, "omr");

        assertEquals("OMR", response.currency);
        assertEquals(new BigDecimal("2.000"), response.convertedPrice);
    }

    @Test
    void invalidCurrencyCodeIsRejectedWith400() {
        ProductResponse response = product("1.000");

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.convert(response, "NOTACURRENCY"));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    private ProductResponse product(String price) {
        ProductResponse response = new ProductResponse();
        response.price = new BigDecimal(price);
        return response;
    }
}
