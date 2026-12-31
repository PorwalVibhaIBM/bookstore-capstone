package com.bookstore.web;

import com.bookstore.dto.Dtos.CartResponse;
import com.bookstore.dto.Dtos.CheckoutRequest;
import com.bookstore.dto.Dtos.CheckoutResponse;
import com.bookstore.dto.Dtos.OrderResponse;
import com.bookstore.dto.Dtos.PayRequest;
import com.bookstore.dto.Dtos.PaymentConfigResponse;
import com.bookstore.service.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping("/payments/config")
    public PaymentConfigResponse paymentConfig() {
        return orders.paymentConfig();
    }

    /** Creates the order from the cart, reserving stock and gift points; payment follows via /pay. */
    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckoutResponse checkout(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CheckoutRequest req) {
        return orders.checkout(CurrentUser.id(jwt), req);
    }

    @PostMapping("/orders/{id}/pay")
    public OrderResponse pay(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                             @Valid @RequestBody PayRequest req) {
        return orders.pay(CurrentUser.id(jwt), id, req);
    }

    @PostMapping("/orders/{id}/cancel")
    public OrderResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return orders.cancel(CurrentUser.id(jwt), id);
    }

    @PostMapping("/orders/{id}/buy-again")
    public CartResponse buyAgain(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return orders.buyAgain(CurrentUser.id(jwt), id);
    }

    @GetMapping("/orders")
    public List<OrderResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return orders.list(CurrentUser.id(jwt));
    }

    @GetMapping("/orders/{id}")
    public OrderResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return orders.get(CurrentUser.id(jwt), id);
    }
}
