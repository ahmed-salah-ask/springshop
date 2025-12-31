package com.company.shop.domain.discount;

import java.math.BigDecimal;

public interface DiscountStrategy {
    /**
     * Check if this strategy supports the given discount context
     */
    boolean supports(DiscountContext context);

    /**
     * Compute the discount amount for the given context
     */
    BigDecimal compute(DiscountContext context);

    /**
     * Get the name of this strategy (for logging/tracking)
     */
    String getName();

    /**
     * Get the discount percentage (for display purposes)
     */
    int getPercentage();
}

