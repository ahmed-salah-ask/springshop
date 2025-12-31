package com.company.shop.domain.discount;

import com.company.shop.domain.model.OrderItem;
import com.company.shop.domain.model.User;
import java.math.BigDecimal;
import java.util.List;

public class DiscountContext {
    private final User user;
    private final List<OrderItem> items;
    private final BigDecimal subtotal;

    public DiscountContext(User user, List<OrderItem> items, BigDecimal subtotal) {
        this.user = user;
        this.items = items;
        this.subtotal = subtotal;
    }

    public User getUser() {
        return user;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }
}

