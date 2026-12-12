package com.example.pricing.application;

import com.example.pricing.domain.event.QuoteGeneratedEvent;
import com.example.pricing.domain.exception.DomainException;
import com.example.pricing.domain.exception.InvalidRequestException;
import com.example.pricing.domain.exception.RequestIdConflictException;
import com.example.pricing.domain.model.CartContext;
import com.example.pricing.domain.model.NormalizedRequest;
import com.example.pricing.domain.model.Quote;
import com.example.pricing.domain.model.QuoteCommand;
import com.example.pricing.domain.model.StoredQuote;
import com.example.pricing.domain.port.QuoteEventPublisher;
import com.example.pricing.domain.port.QuoteStore;
import com.example.pricing.domain.pricing.BaseCartCost;
import com.example.pricing.domain.pricing.CostComponent;
import com.example.pricing.domain.pricing.ExpressShippingDecorator;
import com.example.pricing.domain.pricing.GiftWrapDecorator;
import com.example.pricing.domain.pricing.PricingSettings;
import com.example.pricing.domain.pricing.PricingStrategySelector;
import com.example.pricing.domain.pricing.TaxStrategy;
import com.example.pricing.domain.validation.ValidationHandler;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class CheckoutService {
    private final ValidationHandler validation;
    private final PricingStrategySelector strategies;
    private final TaxStrategy taxStrategy;
    private final PricingSettings settings;
    private final QuoteStore store;
    private final QuoteEventPublisher events;
    private final Clock clock;

    public CheckoutService(ValidationHandler validation, PricingStrategySelector strategies, TaxStrategy taxStrategy,
                           PricingSettings settings, QuoteStore store, QuoteEventPublisher events, Clock clock) {
        this.validation = validation;
        this.strategies = strategies;
        this.taxStrategy = taxStrategy;
        this.settings = settings;
        this.store = store;
        this.events = events;
        this.clock = clock;
    }

    public Quote generateQuote(QuoteCommand command) {
        NormalizedRequest request = NormalizedRequest.from(command);
        Optional<StoredQuote> existing = store.findByRequestId(request.requestId());
        if (existing.isPresent()) {
            return replayOrConflict(request, existing.get());
        }

        CartContext context;
        try {
            context = validation.validate(CartContext.forRequest(request));
        } catch (DomainException failure) {
            // Another request may have committed this ID while validation was running.
            return store.findByRequestId(request.requestId())
                    .map(winner -> replayOrConflict(request, winner))
                    .orElseThrow(() -> failure);
        }

        Quote candidate = price(context);
        Optional<StoredQuote> winner = store.saveIfAbsent(new StoredQuote(request, candidate));
        if (winner.isPresent()) {
            return replayOrConflict(request, winner.get());
        }
        events.publish(new QuoteGeneratedEvent(candidate));
        return candidate;
    }

    public List<Quote> getQuotes(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            throw new InvalidRequestException("customerId is required.");
        }
        return store.findByCustomerId(customerId.strip());
    }

    private Quote replayOrConflict(NormalizedRequest request, StoredQuote existing) {
        if (!existing.request().equals(request)) {
            throw new RequestIdConflictException();
        }
        return existing.quote();
    }

    private Quote price(CartContext context) {
        NormalizedRequest request = context.request();
        BigDecimal subtotal = context.subtotal();
        BigDecimal discount = strategies.select(context).calculateDiscount(subtotal);
        BigDecimal discountedCost = subtotal.subtract(discount);
        BigDecimal taxableAmount = buildFulfillmentCost(discountedCost, request).getCost();
        BigDecimal fees = taxableAmount.subtract(discountedCost);
        BigDecimal tax = taxStrategy.calculateTax(taxableAmount);
        BigDecimal total = taxableAmount.add(tax).setScale(2, RoundingMode.HALF_UP);
        return new Quote(UUID.randomUUID(), request.requestId(), request.customerId(), subtotal, discount, fees,
                tax, total, context.weightKg(), clock.instant());
    }

    private CostComponent buildFulfillmentCost(BigDecimal discountedCost, NormalizedRequest request) {
        CostComponent cost = new BaseCartCost(discountedCost);
        if (request.giftWrap()) {
            cost = new GiftWrapDecorator(cost, settings.giftWrapFee());
        }
        if (request.expressShipping()) {
            cost = new ExpressShippingDecorator(cost, settings.expressShippingFee());
        }
        return cost;
    }
}
