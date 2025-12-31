package com.company.shop.domain.discount.strategies;

import com.company.shop.domain.discount.DiscountContext;
import com.company.shop.domain.discount.DiscountStrategy;
import com.company.shop.domain.model.Role;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class LargeOrder5Strategy implements DiscountStrategy {
    private static final BigDecimal LARGE_ORDER_THRESHOLD = new BigDecimal("500.00");
    private static final int DISCOUNT_PERCENTAGE = 5;

    @Override
    public boolean supports(DiscountContext context) {
        return context.getUser().getRole() != Role.PREMIUM
                && context.getSubtotal().compareTo(LARGE_ORDER_THRESHOLD) > 0;
    }

    @Override
    public BigDecimal compute(DiscountContext context) {
        return context.getSubtotal()
                .multiply(new BigDecimal(DISCOUNT_PERCENTAGE))
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    @Override
    public String getName() {
        return "LargeOrder5Strategy";
    }

    @Override
    public int getPercentage() {
        return DISCOUNT_PERCENTAGE;
    }
}

