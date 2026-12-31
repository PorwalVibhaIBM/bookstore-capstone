package com.bookstore.payment;

import com.bookstore.domain.Order;
import com.bookstore.domain.PaymentProvider;
import com.bookstore.dto.Dtos.PayRequest;

/** Abstraction over the payment provider so the order flow does not depend on a specific gateway. */
public interface PaymentGateway {

    PaymentProvider provider();

    /** Called when an order is created. Returns the gateway reference and (if needed) a client secret. */
    PaymentInitiation initiate(Order order);

    /**
     * Completes the payment for a pending order.
     *
     * @throws com.bookstore.web.ApiException (402) if the payment is declined
     */
    PaymentOutcome pay(Order order, PayRequest request);

    /** Refunds a completed payment (order cancelled within the cancellation window). */
    void refund(Order order);

    /** Releases a payment that was initiated but never completed. */
    void cancelPending(Order order);

    record PaymentInitiation(String reference, String clientSecret) {
    }

    record PaymentOutcome(String methodDetail) {
    }
}
