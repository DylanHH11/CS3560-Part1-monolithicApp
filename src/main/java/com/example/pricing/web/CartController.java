package com.example.pricing.web;

import com.example.pricing.application.CheckoutService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CartController {
    private final CheckoutService checkout;

    public CartController(CheckoutService checkout) {
        this.checkout = checkout;
    }

    @PostMapping(path = "/api/carts/quotes", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public QuoteResponse generateQuote(@RequestBody QuoteRequest request) {
        return QuoteResponse.from(checkout.generateQuote(request.toCommand()));
    }

    @GetMapping(path = "/api/quotes", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<QuoteResponse> getQuotes(@RequestParam("customerId") String customerId) {
        return checkout.getQuotes(customerId).stream().map(QuoteResponse::from).toList();
    }
}
