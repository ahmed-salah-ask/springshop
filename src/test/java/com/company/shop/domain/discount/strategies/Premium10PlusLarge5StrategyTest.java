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

class Premium10PlusLarge5StrategyTest {

    private Premium10PlusLarge5Strategy strategy;
    private User premiumUser;

    @BeforeEach
    void setUp() {
        strategy = new Premium10PlusLarge5Strategy();
        premiumUser = new User("premium", "password", Role.PREMIUM);
    }

    @Test
    void supports_PremiumUserWithLargeOrder_ReturnsTrue() {
        List<OrderItem> items = createItems(600.00);
        DiscountContext context = new DiscountContext(premiumUser, items, new BigDecimal("600.00"));
        
        assertTrue(strategy.supports(context));
    }

    @Test
    void supports_PremiumUserWithSmallOrder_ReturnsFalse() {
        List<OrderItem> items = createItems(400.00);
        DiscountContext context = new DiscountContext(premiumUser, items, new BigDecimal("400.00"));
        
        assertFalse(strategy.supports(context));
    }

    @Test
    void supports_NonPremiumUser_ReturnsFalse() {
        User regularUser = new User("user", "password", Role.USER);
        List<OrderItem> items = createItems(600.00);
        DiscountContext context = new DiscountContext(regularUser, items, new BigDecimal("600.00"));
        
        assertFalse(strategy.supports(context));
    }

    @Test
    void compute_ValidContext_Returns15PercentDiscount() {
        List<OrderItem> items = createItems(600.00);
        DiscountContext context = new DiscountContext(premiumUser, items, new BigDecimal("600.00"));
        
        BigDecimal discount = strategy.compute(context);
        
        assertEquals(new BigDecimal("90.00"), discount); // 15% of 600
    }

    @Test
    void getName_ReturnsCorrectName() {
        assertEquals("Premium10PlusLarge5Strategy", strategy.getName());
    }

    @Test
    void getPercentage_Returns15() {
        assertEquals(15, strategy.getPercentage());
    }

    private List<OrderItem> createItems(double total) {
        List<OrderItem> items = new ArrayList<>();
        Product product = new Product("Test Product", "Description", new BigDecimal(total), 10, "Test");
        OrderItem item = new OrderItem(product, 1);
        items.add(item);
        return items;
    }
}

