package com.company.shop.domain.discount;

import com.company.shop.domain.model.OrderItem;
import com.company.shop.domain.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DiscountAllocationTest {

    private List<OrderItem> items;

    @BeforeEach
    void setUp() {
        items = new ArrayList<>();
        Product product1 = new Product("Product 1", "Desc", new BigDecimal("100.00"), 10, "Cat");
        Product product2 = new Product("Product 2", "Desc", new BigDecimal("200.00"), 10, "Cat");
        Product product3 = new Product("Product 3", "Desc", new BigDecimal("300.00"), 10, "Cat");
        
        items.add(new OrderItem(product1, 1));
        items.add(new OrderItem(product2, 1));
        items.add(new OrderItem(product3, 1));
        
        // Set subtotals
        items.get(0).setSubtotal(new BigDecimal("100.00"));
        items.get(1).setSubtotal(new BigDecimal("200.00"));
        items.get(2).setSubtotal(new BigDecimal("300.00"));
    }

    @Test
    void allocateDiscount_ProportionalAllocation_TotalMatches() {
        BigDecimal totalDiscount = new BigDecimal("30.00"); // 5% of 600
        
        DiscountAllocation.allocateDiscount(items, totalDiscount);
        
        BigDecimal allocatedTotal = items.stream()
                .map(OrderItem::getDiscountApplied)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        assertEquals(totalDiscount, allocatedTotal);
    }

    @Test
    void allocateDiscount_LastItemGetsRoundingCorrection_ExactTotal() {
        BigDecimal totalDiscount = new BigDecimal("33.33"); // Test rounding
        
        DiscountAllocation.allocateDiscount(items, totalDiscount);
        
        BigDecimal allocatedTotal = items.stream()
                .map(OrderItem::getDiscountApplied)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        assertEquals(totalDiscount, allocatedTotal);
    }

    @Test
    void allocateDiscount_EmptyList_NoException() {
        List<OrderItem> emptyItems = new ArrayList<>();
        DiscountAllocation.allocateDiscount(emptyItems, new BigDecimal("10.00"));
        // Should not throw exception
    }

    @Test
    void allocateDiscount_ZeroDiscount_NoAllocation() {
        DiscountAllocation.allocateDiscount(items, BigDecimal.ZERO);
        
        items.forEach(item -> assertEquals(BigDecimal.ZERO, item.getDiscountApplied()));
    }
}

