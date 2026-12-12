package com.example.pricing.infrastructure.config;

import com.example.pricing.application.CheckoutService;
import com.example.pricing.domain.model.CartLine;
import com.example.pricing.domain.model.Quote;
import com.example.pricing.domain.model.QuoteCommand;
import com.example.pricing.domain.pricing.PricingSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class ApplicationConfigTest {
    private ApplicationContextRunner withPricing(String tax, String threshold, String rate, String gift, String express) {
        return new ApplicationContextRunner().withUserConfiguration(ApplicationConfig.class)
                .withPropertyValues("pricing.tax-rate=" + tax, "pricing.bulk-threshold=" + threshold,
                        "pricing.bulk-discount-rate=" + rate, "pricing.gift-wrap-fee=" + gift,
                        "pricing.express-shipping-fee=" + express);
    }

    @Test
    void bindsExactValuesAndDispatchesOneAuditLogThroughSpring(CapturedOutput output) {
        withPricing("0.20", "20.00", "0.25", "1.00", "3.00").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(PricingSettings.class).bulkThreshold()).isEqualTo(new BigDecimal("20.00"));
            CheckoutService checkout = context.getBean(CheckoutService.class);
            QuoteCommand command = new QuoteCommand("audit-id", "alice",
                    List.of(new CartLine("SKU-200", 1)), null, true, false);
            Quote quote = checkout.generateQuote(command);
            assertThat(quote.total()).isEqualTo(new BigDecimal("28.20"));
            assertThat(checkout.generateQuote(command)).isSameAs(quote);
            String logEntry = "Quote generated quoteId=" + quote.quoteId() + " requestId=audit-id customerId=alice";
            assertThat(output.getAll()).containsOnlyOnce(logEntry);
        });
    }

    @Test
    void missingRequiredPricingValueFailsStartup() {
        new ApplicationContextRunner().withUserConfiguration(ApplicationConfig.class)
                .withPropertyValues("pricing.tax-rate=0.0825", "pricing.bulk-threshold=100",
                        "pricing.bulk-discount-rate=0.1", "pricing.gift-wrap-fee=4.99")
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().hasRootCauseMessage("pricing.express-shipping-fee must be nonnegative with at most two decimal places."));
    }

    @ParameterizedTest
    @CsvSource({"1.01, 100, 0.1, 4.99, 14.99, tax-rate", "0.0825, 0, 0.1, 4.99, 14.99, bulk-threshold",
            "0.0825, 100, -0.1, 4.99, 14.99, bulk-discount-rate",
            "0.0825, 100, 0.1, -4.99, 14.99, gift-wrap-fee",
            "0.0825, 100, 0.1, 4.99, 14.999, express-shipping-fee"})
    void invalidPricingValueFailsStartup(String tax, String threshold, String rate, String gift, String express,
                                        String property) {
        withPricing(tax, threshold, rate, gift, express).run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(IllegalArgumentException.class)
                    .hasStackTraceContaining("pricing." + property);
        });
    }
}
