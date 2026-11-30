package com.example.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

public final class PriceCalculator {

    private final DiscountPolicy discountPolicy;

    public PriceCalculator(DiscountPolicy discountPolicy) {
        this.discountPolicy = Objects.requireNonNull(discountPolicy, "discountPolicy");
    }

    public BigDecimal total(List<LineItem> items) {
        BigDecimal subtotal = items.stream()
                .map(LineItem::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return discountPolicy.apply(subtotal).setScale(2, RoundingMode.HALF_EVEN);
    }

    public record LineItem(String sku, int quantity, BigDecimal unitPrice) {

        public LineItem {
            Objects.requireNonNull(sku, "sku");
            Objects.requireNonNull(unitPrice, "unitPrice");
            if (quantity <= 0) {
                throw new IllegalArgumentException("quantity must be positive: " + quantity);
            }
        }

        BigDecimal amount() {
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
    }

    @FunctionalInterface
    public interface DiscountPolicy {
        BigDecimal apply(BigDecimal subtotal);
    }
}
