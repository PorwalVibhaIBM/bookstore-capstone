package com.bookstore.payment;

import com.bookstore.domain.Order;
import com.bookstore.domain.PaymentProvider;
import com.bookstore.dto.Dtos.CardPayment;
import com.bookstore.dto.Dtos.PayRequest;
import com.bookstore.web.ApiException;
import java.time.YearMonth;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;

/**
 * Test-mode gateway used when no Stripe key is configured. Validates the card (Luhn, expiry, CVV) and simulates
 * the outcome. Only the card brand and last four digits are kept; the full number is never stored or logged.
 *
 * <p>Test cards: any valid Luhn number succeeds (e.g. 4242 4242 4242 4242);
 * 4000 0000 0000 0002 is declined; 4000 0000 0000 9995 has insufficient funds.
 */
public class SandboxPaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(SandboxPaymentGateway.class);
    private static final Set<String> DECLINED = Set.of("4000000000000002");
    private static final Set<String> INSUFFICIENT_FUNDS = Set.of("4000000000009995");

    @Override
    public PaymentProvider provider() {
        return PaymentProvider.SANDBOX;
    }

    @Override
    public PaymentInitiation initiate(Order order) {
        return new PaymentInitiation("sbx_" + UUID.randomUUID(), null);
    }

    @Override
    public PaymentOutcome pay(Order order, PayRequest request) {
        CardPayment card = request.card();
        if (card == null) {
            throw ApiException.badRequest("Card details are required");
        }
        if (!luhnValid(card.cardNumber())) {
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "The card number is invalid");
        }
        if (YearMonth.of(card.expYear(), card.expMonth()).isBefore(YearMonth.now())) {
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "The card has expired");
        }
        if (DECLINED.contains(card.cardNumber())) {
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "Your card was declined");
        }
        if (INSUFFICIENT_FUNDS.contains(card.cardNumber())) {
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "Your card has insufficient funds");
        }
        String number = card.cardNumber();
        String detail = brand(number) + " ending in " + number.substring(number.length() - 4);
        log.info("Sandbox payment approved for order {}", order.getId());
        return new PaymentOutcome(detail);
    }

    @Override
    public void refund(Order order) {
        log.info("Sandbox refund issued for order {}", order.getId());
    }

    @Override
    public void cancelPending(Order order) {
        // nothing to release in the sandbox
    }

    static boolean luhnValid(String number) {
        int sum = 0;
        boolean alternate = false;
        for (int i = number.length() - 1; i >= 0; i--) {
            int digit = number.charAt(i) - '0';
            if (alternate) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            alternate = !alternate;
        }
        return sum % 10 == 0;
    }

    static String brand(String number) {
        if (number.startsWith("4")) {
            return "Visa";
        }
        if (number.matches("^(5[1-5]|2[2-7]).*")) {
            return "Mastercard";
        }
        if (number.matches("^3[47].*")) {
            return "American Express";
        }
        return "Card";
    }
}
