package com.company.shop.infrastructure.config;

import com.company.shop.domain.discount.DiscountStrategy;
import com.company.shop.domain.discount.strategies.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

@Configuration
public class DiscountStrategyConfig {

    @Bean
    public List<DiscountStrategy> discountStrategies() {
        // Order matters: first strategy that supports the context will be used
        return Arrays.asList(
                new Premium10PlusLarge5Strategy(),  // Premium + order > 500 → 15%
                new Premium10Strategy(),            // Premium + order ≤ 500 → 10%
                new LargeOrder5Strategy(),         // Non-premium + order > 500 → 5%
                new BulkQuantityDiscountStrategy(), // Bulk quantity (5+ items) → 8%
                new NoDiscountStrategy()           // Fallback (always supports)
        );
    }
}

