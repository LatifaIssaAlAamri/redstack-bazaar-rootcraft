package com.redstack.redstackbazaar.service;

import com.redstack.redstackbazaar.dto.ProductResponse;
import kong.unirest.Unirest;
import kong.unirest.HttpResponse;
import kong.unirest.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Currency;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class CurrencyService {

    private static final Logger log =
            LoggerFactory.getLogger(CurrencyService.class);

    public void convert(ProductResponse response, String currency) {
        String target = currency.toUpperCase(Locale.ROOT);
        try {
            Currency.getInstance(target);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid currency code");
        }
        response.currency = "OMR";
        response.convertedPrice = response.price;
        if (target.equals("OMR")) {
            return;
        }
        try {
            HttpResponse<JsonNode> result = Unirest.get(
                            "https://open.er-api.com/v6/latest/OMR")
                    .connectTimeout(3000).socketTimeout(3000).asJson();
            if (!result.isSuccess()) {
                throw new IllegalStateException("Exchange API failed");
            }
            BigDecimal rate = new BigDecimal(result.getBody().getObject()
                    .getJSONObject("rates").get(target).toString());
            if (rate.signum() <= 0) {
                throw new IllegalStateException("Invalid rate");
            }
            response.convertedPrice = response.price.multiply(rate)
                    .setScale(3, RoundingMode.HALF_UP);
            response.currency = target;
        } catch (Exception ex) {
            log.warn("Currency conversion to {} failed; returning OMR", target);
        }
    }
}

