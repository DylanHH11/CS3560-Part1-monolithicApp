package com.example.pricing.domain.pricing;

import com.example.pricing.domain.model.CartContext;

public final class PricingStrategySelector {
    private final PricingSettings settings;
    private final DiscountCreator noDiscount;
    private final DiscountCreator bulkDiscount;
    private final DiscountCreator promoDiscount;

    public PricingStrategySelector(PricingSettings settings, DiscountCreator noDiscount,
                                   DiscountCreator bulkDiscount, DiscountCreator promoDiscount) {
        this.settings = settings;
        this.noDiscount = noDiscount;
        this.bulkDiscount = bulkDiscount;
        this.promoDiscount = promoDiscount;
    }

    public DiscountStrategy select(CartContext context) {
        if (!settings.qualifiesForBulk(context.subtotal())) {
            return noDiscount.createStrategy();
        }
        if (context.request().promoCode() != null) {
            return promoDiscount.createStrategy();
        }
        return bulkDiscount.createStrategy();
    }
}
