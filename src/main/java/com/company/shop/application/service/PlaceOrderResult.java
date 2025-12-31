package com.company.shop.application.service;

import com.company.shop.domain.discount.DiscountStrategy;
import com.company.shop.domain.model.Order;

public class PlaceOrderResult {
    private final Order order;
    private final DiscountStrategy appliedStrategy;

    public PlaceOrderResult(Order order, DiscountStrategy appliedStrategy) {
        this.order = order;
        this.appliedStrategy = appliedStrategy;
    }

    public Order getOrder() {
        return order;
    }

    public DiscountStrategy getAppliedStrategy() {
        return appliedStrategy;
    }
}

