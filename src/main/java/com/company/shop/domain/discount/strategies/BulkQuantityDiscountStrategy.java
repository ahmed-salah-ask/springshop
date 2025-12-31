package com.company.shop.domain.discount.strategies;

import com.company.shop.domain.discount.DiscountContext;
import com.company.shop.domain.discount.DiscountStrategy;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Bulk Quantity Discount Strategy
 * Applies 8% discount when order contains 5 or more items total
 * This strategy has lower priority than premium/large order discounts
 */
public class BulkQuantityDiscountStrategy implements DiscountStrategy {
    private static final int MIN_QUANTITY_THRESHOLD = 5;
    private static final int DISCOUNT_PERCENTAGE = 8;

    @Override
    public boolean supports(DiscountContext context) {
        // Count total quantity of items in the order
        int totalQuantity = context.getItems().stream()
                .mapToInt(item -> item.getQuantity())
                .sum();
        
        return totalQuantity >= MIN_QUANTITY_THRESHOLD;
    }

    @Override
    public BigDecimal compute(DiscountContext context) {
        return context.getSubtotal()
                .multiply(new BigDecimal(DISCOUNT_PERCENTAGE))
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    @Override
    public String getName() {
        return "BulkQuantityDiscountStrategy";
    }

    @Override
    public int getPercentage() {
        return DISCOUNT_PERCENTAGE;
    }
}

