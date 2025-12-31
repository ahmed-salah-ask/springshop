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

class BulkQuantityDiscountStrategyTest {

    private BulkQuantityDiscountStrategy strategy;
    private User regularUser;

    @BeforeEach
    void setUp() {
        strategy = new BulkQuantityDiscountStrategy();
        regularUser = new User("user", "password", Role.USER);
    }

    @Test
    void supports_OrderWith5Items_ReturnsTrue() {
        List<OrderItem> items = createItemsWithQuantities(5, 100.00);
        DiscountContext context = new DiscountContext(regularUser, items, new BigDecimal("500.00"));
        
        assertTrue(strategy.supports(context));
    }

    @Test
    void supports_OrderWithMoreThan5Items_ReturnsTrue() {
        List<OrderItem> items = createItemsWithQuantities(10, 50.00);
        DiscountContext context = new DiscountContext(regularUser, items, new BigDecimal("500.00"));
        
        assertTrue(strategy.supports(context));
    }

    @Test
    void supports_OrderWithLessThan5Items_ReturnsFalse() {
        List<OrderItem> items = createItemsWithQuantities(4, 100.00);
        DiscountContext context = new DiscountContext(regularUser, items, new BigDecimal("400.00"));
        
        assertFalse(strategy.supports(context));
    }

    @Test
    void supports_MultipleItemsTotaling5_ReturnsTrue() {
        List<OrderItem> items = new ArrayList<>();
        Product product1 = new Product("Product 1", "Desc", new BigDecimal("100.00"), 10, "Cat");
        Product product2 = new Product("Product 2", "Desc", new BigDecimal("200.00"), 10, "Cat");
        items.add(new OrderItem(product1, 2));
        items.add(new OrderItem(product2, 3));
        
        DiscountContext context = new DiscountContext(regularUser, items, new BigDecimal("800.00"));
        
        assertTrue(strategy.supports(context));
    }

    @Test
    void compute_ValidContext_Returns8PercentDiscount() {
        List<OrderItem> items = createItemsWithQuantities(5, 100.00);
        DiscountContext context = new DiscountContext(regularUser, items, new BigDecimal("500.00"));
        
        BigDecimal discount = strategy.compute(context);
        
        assertEquals(new BigDecimal("40.00"), discount); // 8% of 500
    }

    @Test
    void getName_ReturnsCorrectName() {
        assertEquals("BulkQuantityDiscountStrategy", strategy.getName());
    }

    @Test
    void getPercentage_Returns8() {
        assertEquals(8, strategy.getPercentage());
    }

    private List<OrderItem> createItemsWithQuantities(int totalQuantity, double pricePerItem) {
        List<OrderItem> items = new ArrayList<>();
        Product product = new Product("Test Product", "Description", new BigDecimal(pricePerItem), 10, "Test");
        OrderItem item = new OrderItem(product, totalQuantity);
        items.add(item);
        return items;
    }
}

