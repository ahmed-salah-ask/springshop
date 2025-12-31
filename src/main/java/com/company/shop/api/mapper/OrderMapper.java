package com.company.shop.api.mapper;

import com.company.shop.api.dto.order.OrderResponse;
import com.company.shop.domain.discount.DiscountStrategy;
import com.company.shop.domain.model.Order;
import com.company.shop.domain.model.OrderItem;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order, DiscountStrategy appliedStrategy) {
        if (order == null) {
            return null;
        }
        OrderResponse response = new OrderResponse();
        response.setId(order.getId());
        response.setUserId(order.getUser().getId());
        response.setItems(order.getItems().stream()
                .map(this::toItemResponse)
                .toList());
        response.setSubtotal(order.getSubtotal());
        response.setTotalDiscount(order.getTotalDiscount());
        response.setTotal(order.getTotal());
        response.setCreatedAt(order.getCreatedAt());

        if (appliedStrategy != null) {
            OrderResponse.AppliedDiscount discount = new OrderResponse.AppliedDiscount();
            discount.setStrategy(appliedStrategy.getName());
            discount.setPercentage(appliedStrategy.getPercentage());
            discount.setDescription(buildDiscountDescription(appliedStrategy));
            response.setAppliedDiscount(discount);
        } else if (order.getAppliedDiscountStrategy() != null) {
            // Fallback if strategy not available
            OrderResponse.AppliedDiscount discount = new OrderResponse.AppliedDiscount();
            discount.setStrategy(order.getAppliedDiscountStrategy());
            discount.setPercentage(0);
            discount.setDescription("Discount applied");
            response.setAppliedDiscount(discount);
        }

        return response;
    }

    private OrderResponse.OrderItemResponse toItemResponse(OrderItem item) {
        OrderResponse.OrderItemResponse response = new OrderResponse.OrderItemResponse();
        response.setProductId(item.getProduct().getId());
        response.setProductName(item.getProduct().getName());
        response.setQuantity(item.getQuantity());
        response.setUnitPrice(item.getUnitPrice());
        response.setSubtotal(item.getSubtotal());
        response.setDiscountApplied(item.getDiscountApplied());
        return response;
    }

    private String buildDiscountDescription(DiscountStrategy strategy) {
        return switch (strategy.getName()) {
            case "Premium10PlusLarge5Strategy" -> "Premium user with large order discount (15%)";
            case "Premium10Strategy" -> "Premium user discount (10%)";
            case "LargeOrder5Strategy" -> "Large order discount (5%)";
            case "BulkQuantityDiscountStrategy" -> "Bulk quantity discount (8% for 5+ items)";
            case "NoDiscountStrategy" -> "No discount applied";
            default -> "Discount applied (" + strategy.getPercentage() + "%)";
        };
    }
}

