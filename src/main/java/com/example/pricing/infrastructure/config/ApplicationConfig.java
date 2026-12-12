package com.example.pricing.infrastructure.config;

import com.example.pricing.application.CheckoutService;
import com.example.pricing.domain.catalog.ProductCatalog;
import com.example.pricing.domain.port.QuoteEventPublisher;
import com.example.pricing.domain.port.QuoteStore;
import com.example.pricing.domain.pricing.BulkDiscountCreator;
import com.example.pricing.domain.pricing.NoDiscountCreator;
import com.example.pricing.domain.pricing.PricingSettings;
import com.example.pricing.domain.pricing.PricingStrategySelector;
import com.example.pricing.domain.pricing.PromoDiscountCreator;
import com.example.pricing.domain.pricing.StandardTaxStrategy;
import com.example.pricing.domain.pricing.TaxStrategy;
import com.example.pricing.domain.validation.CartValidationHandler;
import com.example.pricing.domain.validation.PromoValidationHandler;
import com.example.pricing.domain.validation.StockValidationHandler;
import com.example.pricing.domain.validation.ValidationHandler;
import com.example.pricing.infrastructure.event.QuoteAuditListener;
import com.example.pricing.infrastructure.event.SpringQuoteEventPublisher;
import com.example.pricing.infrastructure.persistence.InMemoryQuoteStore;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PricingProperties.class)
public class ApplicationConfig {
    @Bean
    PricingSettings pricingSettings(PricingProperties properties) {
        return properties.toSettings();
    }

    @Bean
    ProductCatalog productCatalog() {
        return SeededCatalog.create();
    }

    @Bean
    ValidationHandler validationChain(ProductCatalog catalog, PricingSettings settings) {
        return new CartValidationHandler(new StockValidationHandler(catalog, new PromoValidationHandler(settings)));
    }

    @Bean
    PricingStrategySelector pricingStrategies(PricingSettings settings) {
        return new PricingStrategySelector(settings, new NoDiscountCreator(),
                new BulkDiscountCreator(settings), new PromoDiscountCreator(settings));
    }

    @Bean
    TaxStrategy taxStrategy(PricingSettings settings) {
        return new StandardTaxStrategy(settings);
    }

    @Bean
    QuoteStore quoteStore() {
        return new InMemoryQuoteStore();
    }

    @Bean
    QuoteEventPublisher quoteEventPublisher(ApplicationEventPublisher publisher) {
        return new SpringQuoteEventPublisher(publisher);
    }

    @Bean
    QuoteAuditListener quoteAuditListener() {
        return new QuoteAuditListener();
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    CheckoutService checkoutService(ValidationHandler validation, PricingStrategySelector strategies,
                                    TaxStrategy taxStrategy, PricingSettings settings, QuoteStore store,
                                    QuoteEventPublisher events, Clock clock) {
        return new CheckoutService(validation, strategies, taxStrategy, settings, store, events, clock);
    }
}
