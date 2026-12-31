package com.bookstore.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app")
public record AppProperties(Jwt jwt, Security security, Payment payment) {

    public record Jwt(String secret, @DefaultValue("60") long ttlMinutes) {
    }

    public record Security(@DefaultValue("true") boolean cookieSecure) {
    }

    public record Payment(Stripe stripe, @DefaultValue("30") long pendingOrderTtlMinutes) {
    }

    public record Stripe(String secretKey, String publishableKey) {

        public boolean enabled() {
            return secretKey != null && !secretKey.isBlank();
        }
    }
}
