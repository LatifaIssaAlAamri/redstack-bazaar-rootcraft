package com.redstack.redstackbazaar.rule;

import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public abstract class BaseCategoryRule implements CategoryRule {

    protected void require(boolean valid, String message) {
        if (!valid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    @Override
    public BigDecimal calculateFee(BigDecimal lineTotal) {
        return BigDecimal.ZERO;
    }
}
