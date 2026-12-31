package com.bookstore.payment;

import com.bookstore.domain.Order;
import com.bookstore.domain.PaymentProvider;
import com.bookstore.dto.Dtos.PayRequest;
import com.bookstore.web.ApiException;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.net.RequestOptions;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;

/**
 * Stripe PaymentIntents integration. The card is entered in Stripe Elements in the browser, so card data never
 * reaches this server (PCI scope stays minimal). The server creates the intent, then verifies its status and
 * amount before marking the order paid.
 */
public class StripePaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(StripePaymentGateway.class);
    private static final String CURRENCY = "usd";

    private final RequestOptions options;

    public StripePaymentGateway(String secretKey) {
        this.options = RequestOptions.builder().setApiKey(secretKey).build();
    }

    @Override
    public PaymentProvider provider() {
        return PaymentProvider.STRIPE;
    }

    @Override
    public PaymentInitiation initiate(Order order) {
        PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                .setAmount(toMinorUnits(order.getTotal()))
                .setCurrency(CURRENCY)
                .putMetadata("order_id", String.valueOf(order.getId()))
                .setAutomaticPaymentMethods(PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                        .setEnabled(true)
                        .setAllowRedirects(PaymentIntentCreateParams.AutomaticPaymentMethods.AllowRedirects.NEVER)
                        .build())
                .build();
        try {
            PaymentIntent intent = PaymentIntent.create(params, options);
            return new PaymentInitiation(intent.getId(), intent.getClientSecret());
        } catch (StripeException e) {
            throw unavailable("create payment intent", e);
        }
    }

    @Override
    public PaymentOutcome pay(Order order, PayRequest request) {
        String intentId = request.paymentIntentId();
        if (intentId == null || !intentId.equals(order.getPaymentReference())) {
            throw ApiException.badRequest("Payment reference does not match this order");
        }
        try {
            PaymentIntent intent = PaymentIntent.retrieve(intentId, options);
            if (!"succeeded".equals(intent.getStatus())
                    || !Long.valueOf(toMinorUnits(order.getTotal())).equals(intent.getAmountReceived())) {
                throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "Payment has not been completed");
            }
            return new PaymentOutcome("Card (Stripe)");
        } catch (StripeException e) {
            throw unavailable("verify payment intent", e);
        }
    }

    @Override
    public void refund(Order order) {
        try {
            Refund.create(RefundCreateParams.builder().setPaymentIntent(order.getPaymentReference()).build(),
                    options);
        } catch (StripeException e) {
            throw unavailable("refund payment", e);
        }
    }

    @Override
    public void cancelPending(Order order) {
        try {
            PaymentIntent.retrieve(order.getPaymentReference(), options).cancel(options);
        } catch (StripeException e) {
            // A failed cancel only leaves an unused intent behind; do not block releasing stock.
            log.warn("Could not cancel Stripe payment intent for order {}: {}", order.getId(), e.getCode());
        }
    }

    private static long toMinorUnits(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }

    private static ApiException unavailable(String action, StripeException e) {
        log.error("Stripe call failed ({}): code={}", action, e.getCode(), e);
        return new ApiException(HttpStatus.BAD_GATEWAY, "Payment service is temporarily unavailable");
    }
}
