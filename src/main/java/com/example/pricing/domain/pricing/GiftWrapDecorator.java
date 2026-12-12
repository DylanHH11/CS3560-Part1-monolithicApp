package com.example.pricing.domain.pricing;

import java.math.BigDecimal;

public final class GiftWrapDecorator extends CostDecorator {
    private final BigDecimal fee;

    public GiftWrapDecorator(CostComponent wrapped, BigDecimal fee) {
        super(wrapped);
        this.fee = fee;
    }

    @Override
    public BigDecimal getCost() {
        return wrapped.getCost().add(fee);
    }

    @Override
    public String getDescription() {
        return wrapped.getDescription() + " + Gift wrap";
    }
}
