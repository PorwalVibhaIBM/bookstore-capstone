package com.bookstore.dto;

import com.bookstore.domain.Address;
import com.bookstore.domain.Book;
import com.bookstore.domain.Brand;
import com.bookstore.domain.CartItem;
import com.bookstore.domain.Category;
import com.bookstore.domain.Order;
import com.bookstore.domain.OrderItem;
import com.bookstore.domain.OrderStatus;
import com.bookstore.domain.PaymentProvider;
import com.bookstore.domain.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** All request/response payloads of the REST API. */
public final class Dtos {

    private Dtos() {
    }

    // ---- auth ----
    public record RegisterRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Size(max = 120) String fullName) {
        @Override
        public String toString() {
            return "RegisterRequest[email=" + email + ", password=***]";
        }
    }

    public record LoginRequest(@NotBlank @Size(max = 255) String email, @NotBlank @Size(max = 72) String password) {
        @Override
        public String toString() {
            return "LoginRequest[email=" + email + ", password=***]";
        }
    }

    public record UserResponse(Long id, String email, String fullName, int giftPoints) {
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getGiftPoints());
        }
    }

    // ---- catalogue ----
    public record CategoryResponse(Long id, String name, String slug) {
        public static CategoryResponse from(Category c) {
            return new CategoryResponse(c.getId(), c.getName(), c.getSlug());
        }
    }

    public record BrandResponse(Long id, String name) {
        public static BrandResponse from(Brand b) {
            return new BrandResponse(b.getId(), b.getName());
        }
    }

    public record BookResponse(Long id, String title, String author, String description, BigDecimal price, int stock,
                               boolean inStock, String coverColor, CategoryResponse category, BrandResponse brand,
                               LocalDate estimatedDelivery) {
        public static BookResponse from(Book b) {
            return new BookResponse(b.getId(), b.getTitle(), b.getAuthor(), b.getDescription(), b.getPrice(),
                    b.getStock(), b.getStock() > 0, b.getCoverColor(), CategoryResponse.from(b.getCategory()),
                    BrandResponse.from(b.getBrand()), b.estimatedDelivery());
        }
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
    }

    // ---- cart ----
    public record AddToCartRequest(@NotNull Long bookId, @Min(1) @Max(20) int quantity) {
    }

    public record UpdateCartItemRequest(@Min(1) @Max(20) int quantity) {
    }

    public record CartItemResponse(Long bookId, BookResponse book, int quantity, BigDecimal lineTotal) {
        public static CartItemResponse from(CartItem i) {
            return new CartItemResponse(i.getBook().getId(), BookResponse.from(i.getBook()), i.getQuantity(),
                    i.getBook().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())));
        }
    }

    public record CartResponse(List<CartItemResponse> items, BigDecimal subtotal, int itemCount) {
    }

    // ---- addresses ----
    public record AddressRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Size(max = 200) String line1,
            @Size(max = 200) String line2,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 100) String state,
            @NotBlank @Size(max = 20) String postalCode,
            @NotBlank @Size(max = 100) String country) {
    }

    public record AddressResponse(Long id, String fullName, String line1, String line2, String city, String state,
                                  String postalCode, String country) {
        public static AddressResponse from(Address a) {
            return new AddressResponse(a.getId(), a.getFullName(), a.getLine1(), a.getLine2(), a.getCity(),
                    a.getState(), a.getPostalCode(), a.getCountry());
        }
    }

    // ---- checkout & payment ----
    public record CheckoutRequest(@NotNull Long addressId, @Min(0) int giftPoints) {
    }

    /** Card details for the sandbox gateway. Never logged or stored (only brand + last four digits are kept). */
    public record CardPayment(
            @NotBlank @Pattern(regexp = "\\d{12,19}") String cardNumber,
            @Min(1) @Max(12) int expMonth,
            @Min(2000) @Max(2100) int expYear,
            @NotBlank @Pattern(regexp = "\\d{3,4}") String cvv,
            @NotBlank @Size(max = 120) String nameOnCard) {
        @Override
        public String toString() {
            return "CardPayment[***]";
        }
    }

    /** Sandbox: {@code card}. Stripe: {@code paymentIntentId} after Stripe.js confirmed the payment. */
    public record PayRequest(@Valid CardPayment card, @Size(max = 100) String paymentIntentId) {
    }

    public record PaymentConfigResponse(PaymentProvider provider, String publishableKey) {
    }

    public record PaymentInfo(PaymentProvider provider, String publishableKey, String clientSecret) {
    }

    public record CheckoutResponse(OrderResponse order, PaymentInfo payment) {
    }

    // ---- orders ----
    public record OrderItemResponse(Long bookId, String title, BigDecimal unitPrice, int quantity,
                                    BigDecimal lineTotal, String coverColor) {
        public static OrderItemResponse from(OrderItem i) {
            return new OrderItemResponse(i.getBook().getId(), i.getTitle(), i.getUnitPrice(), i.getQuantity(),
                    i.lineTotal(), i.getBook().getCoverColor());
        }
    }

    public record OrderResponse(Long id, OrderStatus status, List<OrderItemResponse> items, BigDecimal subtotal,
                                int pointsRedeemed, BigDecimal discount, BigDecimal total, int pointsEarned,
                                AddressResponse shippingAddress, PaymentProvider paymentProvider,
                                String paymentMethodDetail, Instant createdAt, Instant paidAt, Instant cancelledAt,
                                LocalDate estimatedDelivery, boolean cancellable, Instant cancellableUntil) {
        public static OrderResponse from(Order o) {
            AddressResponse ship = new AddressResponse(null, o.getShipFullName(), o.getShipLine1(), o.getShipLine2(),
                    o.getShipCity(), o.getShipState(), o.getShipPostalCode(), o.getShipCountry());
            return new OrderResponse(o.getId(), o.getStatus(),
                    o.getItems().stream().map(OrderItemResponse::from).toList(), o.getSubtotal(),
                    o.getPointsRedeemed(), o.getDiscount(), o.getTotal(), o.getPointsEarned(), ship,
                    o.getPaymentProvider(), o.getPaymentMethodDetail(), o.getCreatedAt(), o.getPaidAt(),
                    o.getCancelledAt(), o.getEstimatedDelivery(), o.isCancellableBy(Instant.now()),
                    o.cancellableUntil());
        }
    }
}
