package com.example.pricing.domain.pricing;

public abstract class CostDecorator implements CostComponent {
    protected final CostComponent wrapped;

    protected CostDecorator(CostComponent wrapped) {
        this.wrapped = wrapped;
    }
}
