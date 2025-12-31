package com.company.shop.domain.discount;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.List;

@Component
public class DiscountResolver {
    private final List<DiscountStrategy> strategies;

    public DiscountResolver(List<DiscountStrategy> strategies) {
        this.strategies = strategies;
    }

    /**
     * Resolves the appropriate discount strategy using Chain of Responsibility pattern.
     * Returns the first strategy that supports the context.
     */
    public DiscountStrategy resolve(DiscountContext context) {
        return strategies.stream()
                .filter(strategy -> strategy.supports(context))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No discount strategy found (should have NoDiscountStrategy as fallback)"));
    }

    /**
     * Computes the discount amount using the resolved strategy
     */
    public BigDecimal computeDiscount(DiscountContext context) {
        DiscountStrategy strategy = resolve(context);
        return strategy.compute(context);
    }
}

