package com.company.shop.domain.discount;

import com.company.shop.domain.model.OrderItem;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class DiscountAllocation {

    /**
     * Allocates the total discount amount proportionally to order items.
     * The last item receives any rounding correction to ensure the total matches exactly.
     */
    public static void allocateDiscount(List<OrderItem> items, BigDecimal totalDiscount) {
        if (items.isEmpty() || totalDiscount.compareTo(BigDecimal.ZERO) == 0) {
            return;
        }

        BigDecimal totalSubtotal = items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalSubtotal.compareTo(BigDecimal.ZERO) == 0) {
            return;
        }

        BigDecimal allocated = BigDecimal.ZERO;
        int lastIndex = items.size() - 1;

        // Allocate proportionally to all items except the last
        for (int i = 0; i < lastIndex; i++) {
            OrderItem item = items.get(i);
            BigDecimal proportion = item.getSubtotal()
                    .divide(totalSubtotal, 10, RoundingMode.HALF_UP);
            BigDecimal itemDiscount = totalDiscount
                    .multiply(proportion)
                    .setScale(2, RoundingMode.HALF_UP);
            item.setDiscountApplied(itemDiscount);
            allocated = allocated.add(itemDiscount);
        }

        // Last item gets the remainder to ensure exact total
        OrderItem lastItem = items.get(lastIndex);
        BigDecimal lastItemDiscount = totalDiscount.subtract(allocated);
        lastItem.setDiscountApplied(lastItemDiscount);
    }
}

