package com.example.pricing.domain.validation;

import com.example.pricing.domain.exception.InvalidPromoException;
import com.example.pricing.domain.model.CartContext;
import com.example.pricing.domain.pricing.PricingSettings;

public final class PromoValidationHandler extends ValidationHandler {
    private final PricingSettings settings;

    public PromoValidationHandler(PricingSettings settings) {
        super(null);
        this.settings = settings;
    }

    @Override
    protected CartContext handle(CartContext context) {
        String promo = context.request().promoCode();
        if (promo != null && (!promo.equals("BULK10") || !settings.qualifiesForBulk(context.subtotal()))) {
            throw new InvalidPromoException();
        }
        return context;
    }
}
