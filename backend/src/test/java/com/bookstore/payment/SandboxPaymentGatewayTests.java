package com.bookstore.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bookstore.dto.Dtos.CardPayment;
import com.bookstore.dto.Dtos.PayRequest;
import com.bookstore.web.ApiException;
import org.junit.jupiter.api.Test;

class SandboxPaymentGatewayTests {

    private final SandboxPaymentGateway gateway = new SandboxPaymentGateway();

    @Test
    void luhnAndBrandDetection() {
        assertThat(SandboxPaymentGateway.luhnValid("4242424242424242")).isTrue();
        assertThat(SandboxPaymentGateway.luhnValid("4242424242424241")).isFalse();
        assertThat(SandboxPaymentGateway.brand("5555555555554444")).isEqualTo("Mastercard");
        assertThat(SandboxPaymentGateway.brand("378282246310005")).isEqualTo("American Express");
    }

    @Test
    void rejectsInvalidAndExpiredCards() {
        assertThatThrownBy(() -> gateway.pay(null, pay("4242424242424241", 12, 2099)))
                .isInstanceOf(ApiException.class).hasMessage("The card number is invalid");
        assertThatThrownBy(() -> gateway.pay(null, pay("4242424242424242", 1, 2020)))
                .isInstanceOf(ApiException.class).hasMessage("The card has expired");
        assertThatThrownBy(() -> gateway.pay(null, new PayRequest(null, null)))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void cardDetailsAreNeverPrinted() {
        CardPayment card = new CardPayment("4242424242424242", 12, 2099, "123", "Test");
        assertThat(card.toString()).doesNotContain("4242").doesNotContain("123");
    }

    private static PayRequest pay(String number, int month, int year) {
        return new PayRequest(new CardPayment(number, month, year, "123", "Test"), null);
    }
}
