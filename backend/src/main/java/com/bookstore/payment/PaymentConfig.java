package com.bookstore.payment;

import com.bookstore.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentConfig {

    private static final Logger log = LoggerFactory.getLogger(PaymentConfig.class);

    /** Stripe when STRIPE_SECRET_KEY is set, otherwise the sandbox gateway. */
    @Bean
    PaymentGateway paymentGateway(AppProperties props) {
        AppProperties.Stripe stripe = props.payment().stripe();
        if (stripe != null && stripe.enabled()) {
            log.info("Payment gateway: Stripe");
            return new StripePaymentGateway(stripe.secretKey());
        }
        log.warn("Payment gateway: SANDBOX (no STRIPE_SECRET_KEY configured) - no real money is moved");
        return new SandboxPaymentGateway();
    }
}
