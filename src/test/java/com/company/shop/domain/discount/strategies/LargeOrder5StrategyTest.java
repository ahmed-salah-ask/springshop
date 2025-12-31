package com.company.shop.domain.discount.strategies;

import com.company.shop.domain.discount.DiscountContext;
import com.company.shop.domain.model.OrderItem;
import com.company.shop.domain.model.Product;
import com.company.shop.domain.model.Role;
import com.company.shop.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LargeOrder5StrategyTest {

    private LargeOrder5Strategy strategy;
    private User regularUser;

    @BeforeEach
    void setUp() {
        strategy = new LargeOrder5Strategy();
        regularUser = new User("user", "password", Role.USER);
    }

    @Test
    void supports_RegularUserWithLargeOrder_ReturnsTrue() {
        List<OrderItem> items = createItems(600.00);
        DiscountContext context = new DiscountContext(regularUser, items, new BigDecimal("600.00"));
        
        assertTrue(strategy.supports(context));
    }

    @Test
    void supports_RegularUserWithSmallOrder_ReturnsFalse() {
        List<OrderItem> items = createItems(400.00);
        DiscountContext context = new DiscountContext(regularUser, items, new BigDecimal("400.00"));
        
        assertFalse(strategy.supports(context));
    }

    @Test
    void supports_PremiumUser_ReturnsFalse() {
        User premiumUser = new User("premium", "password", Role.PREMIUM);
        List<OrderItem> items = createItems(600.00);
        DiscountContext context = new DiscountContext(premiumUser, items, new BigDecimal("600.00"));
        
        assertFalse(strategy.supports(context));
    }

    @Test
    void compute_ValidContext_Returns5PercentDiscount() {
        List<OrderItem> items = createItems(600.00);
        DiscountContext context = new DiscountContext(regularUser, items, new BigDecimal("600.00"));
        
        BigDecimal discount = strategy.compute(context);
        
        assertEquals(new BigDecimal("30.00"), discount); // 5% of 600
    }

    @Test
    void getName_ReturnsCorrectName() {
        assertEquals("LargeOrder5Strategy", strategy.getName());
    }

    @Test
    void getPercentage_Returns5() {
        assertEquals(5, strategy.getPercentage());
    }

    private List<OrderItem> createItems(double total) {
        List<OrderItem> items = new ArrayList<>();
        Product product = new Product("Test Product", "Description", new BigDecimal(total), 10, "Test");
        OrderItem item = new OrderItem(product, 1);
        items.add(item);
        return items;
    }
}

