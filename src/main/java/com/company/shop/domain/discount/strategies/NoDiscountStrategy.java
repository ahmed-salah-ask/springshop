package com.company.shop.domain.discount.strategies;

import com.company.shop.domain.discount.DiscountContext;
import com.company.shop.domain.discount.DiscountStrategy;
import java.math.BigDecimal;

public class NoDiscountStrategy implements DiscountStrategy {
    @Override
    public boolean supports(DiscountContext context) {
        return true; // Always supports (fallback)
    }

    @Override
    public BigDecimal compute(DiscountContext context) {
        return BigDecimal.ZERO;
    }

    @Override
    public String getName() {
        return "NoDiscountStrategy";
    }

    @Override
    public int getPercentage() {
        return 0;
    }
}

