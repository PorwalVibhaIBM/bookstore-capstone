package com.bookstore.web;

import com.bookstore.dto.Dtos.AddToCartRequest;
import com.bookstore.dto.Dtos.AddressRequest;
import com.bookstore.dto.Dtos.AddressResponse;
import com.bookstore.dto.Dtos.BookResponse;
import com.bookstore.dto.Dtos.CartResponse;
import com.bookstore.dto.Dtos.UpdateCartItemRequest;
import com.bookstore.service.AddressService;
import com.bookstore.service.CartService;
import com.bookstore.service.RecommendationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Shopping cart, recommendations and delivery addresses of the signed-in customer. */
@RestController
@RequestMapping("/api")
public class CartController {

    private final CartService cart;
    private final RecommendationService recommendations;
    private final AddressService addresses;

    public CartController(CartService cart, RecommendationService recommendations, AddressService addresses) {
        this.cart = cart;
        this.recommendations = recommendations;
        this.addresses = addresses;
    }

    @GetMapping("/cart")
    public CartResponse cart(@AuthenticationPrincipal Jwt jwt) {
        return cart.get(CurrentUser.id(jwt));
    }

    @PostMapping("/cart/items")
    public CartResponse add(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddToCartRequest req) {
        return cart.add(CurrentUser.id(jwt), req.bookId(), req.quantity());
    }

    @PutMapping("/cart/items/{bookId}")
    public CartResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long bookId,
                               @Valid @RequestBody UpdateCartItemRequest req) {
        return cart.update(CurrentUser.id(jwt), bookId, req.quantity());
    }

    @DeleteMapping("/cart/items/{bookId}")
    public CartResponse remove(@AuthenticationPrincipal Jwt jwt, @PathVariable Long bookId) {
        return cart.remove(CurrentUser.id(jwt), bookId);
    }

    @GetMapping("/recommendations")
    public List<BookResponse> recommendations(@AuthenticationPrincipal Jwt jwt) {
        return recommendations.forUser(CurrentUser.id(jwt));
    }

    @GetMapping("/addresses")
    public List<AddressResponse> addresses(@AuthenticationPrincipal Jwt jwt) {
        return addresses.list(CurrentUser.id(jwt));
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse createAddress(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddressRequest req) {
        return addresses.create(CurrentUser.id(jwt), req);
    }
}
