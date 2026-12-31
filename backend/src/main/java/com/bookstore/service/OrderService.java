package com.bookstore.service;

import com.bookstore.config.AppProperties;
import com.bookstore.domain.Address;
import com.bookstore.domain.Book;
import com.bookstore.domain.CartItem;
import com.bookstore.domain.Order;
import com.bookstore.domain.OrderItem;
import com.bookstore.domain.OrderStatus;
import com.bookstore.domain.PaymentProvider;
import com.bookstore.domain.User;
import com.bookstore.dto.Dtos.CartResponse;
import com.bookstore.dto.Dtos.CheckoutRequest;
import com.bookstore.dto.Dtos.CheckoutResponse;
import com.bookstore.dto.Dtos.OrderResponse;
import com.bookstore.dto.Dtos.PayRequest;
import com.bookstore.dto.Dtos.PaymentConfigResponse;
import com.bookstore.dto.Dtos.PaymentInfo;
import com.bookstore.payment.PaymentGateway;
import com.bookstore.payment.PaymentGateway.PaymentInitiation;
import com.bookstore.payment.PaymentGateway.PaymentOutcome;
import com.bookstore.repo.AddressRepository;
import com.bookstore.repo.BookRepository;
import com.bookstore.repo.CartItemRepository;
import com.bookstore.repo.OrderRepository;
import com.bookstore.repo.UserRepository;
import com.bookstore.web.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Order lifecycle: checkout (reserve stock + gift points) -> pay -> optional cancel within 48 hours.
 * Lock order is always order -> user -> books so concurrent requests cannot deadlock.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    /** Each redeemed gift point is worth this much off the order. */
    public static final BigDecimal POINT_VALUE = new BigDecimal("0.10");
    /** Gift points may cover at most this share of the subtotal (keeps a real charge for the gateway). */
    public static final BigDecimal MAX_POINTS_SHARE = new BigDecimal("0.50");
    /** One gift point is earned per this many dollars actually paid. */
    public static final BigDecimal DOLLARS_PER_EARNED_POINT = BigDecimal.TEN;

    private final OrderRepository orders;
    private final UserRepository users;
    private final BookRepository books;
    private final CartItemRepository carts;
    private final AddressRepository addresses;
    private final CartService cartService;
    private final PaymentGateway gateway;
    private final AppProperties props;

    public OrderService(OrderRepository orders, UserRepository users, BookRepository books,
                        CartItemRepository carts, AddressRepository addresses, CartService cartService,
                        PaymentGateway gateway, AppProperties props) {
        this.orders = orders;
        this.users = users;
        this.books = books;
        this.carts = carts;
        this.addresses = addresses;
        this.cartService = cartService;
        this.gateway = gateway;
        this.props = props;
    }

    public PaymentConfigResponse paymentConfig() {
        return new PaymentConfigResponse(gateway.provider(), publishableKey());
    }

    @Transactional
    public CheckoutResponse checkout(Long userId, CheckoutRequest req) {
        User user = users.findByIdForUpdate(userId).orElseThrow(() -> ApiException.notFound("User"));
        List<CartItem> cart = carts.findByUserIdOrderById(userId);
        if (cart.isEmpty()) {
            throw ApiException.badRequest("Your cart is empty");
        }
        Address address = addresses.findByIdAndUserId(req.addressId(), userId)
                .orElseThrow(() -> ApiException.notFound("Address"));

        Map<Long, Book> lockedBooks = books
                .findAllForUpdate(cart.stream().map(i -> i.getBook().getId()).toList()).stream()
                .collect(Collectors.toMap(Book::getId, Function.identity()));

        BigDecimal subtotal = BigDecimal.ZERO;
        int maxLeadDays = 0;
        for (CartItem item : cart) {
            Book book = lockedBooks.get(item.getBook().getId());
            if (book.getStock() < item.getQuantity()) {
                throw ApiException.conflict("Not enough stock for '" + book.getTitle() + "' (available: "
                        + book.getStock() + ")");
            }
            subtotal = subtotal.add(book.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            maxLeadDays = Math.max(maxLeadDays, book.getLeadTimeDays());
        }

        int points = req.giftPoints();
        if (points > user.getGiftPoints()) {
            throw ApiException.badRequest("You do not have that many gift points");
        }
        int maxPoints = subtotal.multiply(MAX_POINTS_SHARE).divide(POINT_VALUE, 0, RoundingMode.DOWN).intValue();
        if (points > maxPoints) {
            throw ApiException.badRequest("Gift points can cover at most half of the order (" + maxPoints
                    + " points)");
        }
        BigDecimal discount = POINT_VALUE.multiply(BigDecimal.valueOf(points)).setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal total = subtotal.subtract(discount);
        int pointsEarned = total.divide(DOLLARS_PER_EARNED_POINT, 0, RoundingMode.DOWN).intValue();

        Order order = new Order(user, address, subtotal, points, discount, total, pointsEarned,
                LocalDate.now().plusDays(maxLeadDays));
        for (CartItem item : cart) {
            Book book = lockedBooks.get(item.getBook().getId());
            order.getItems().add(new OrderItem(order, book, item.getQuantity()));
            book.setStock(book.getStock() - item.getQuantity());
        }
        user.setGiftPoints(user.getGiftPoints() - points);
        orders.saveAndFlush(order);

        PaymentInitiation initiation = gateway.initiate(order);
        order.setPaymentProvider(gateway.provider());
        order.setPaymentReference(initiation.reference());
        carts.deleteByUserId(userId);

        return new CheckoutResponse(OrderResponse.from(order),
                new PaymentInfo(gateway.provider(), publishableKey(), initiation.clientSecret()));
    }

    @Transactional
    public OrderResponse pay(Long userId, Long orderId, PayRequest req) {
        Order order = orders.findByIdAndUserIdForUpdate(orderId, userId)
                .orElseThrow(() -> ApiException.notFound("Order"));
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw ApiException.conflict("This order is not awaiting payment");
        }
        PaymentOutcome outcome = gateway.pay(order, req); // throws (402) if declined; nothing has changed yet
        order.setStatus(OrderStatus.PAID);
        order.setPaidAt(Instant.now());
        order.setPaymentMethodDetail(outcome.methodDetail());
        User user = users.findByIdForUpdate(userId).orElseThrow(() -> ApiException.notFound("User"));
        user.setGiftPoints(user.getGiftPoints() + order.getPointsEarned());
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse cancel(Long userId, Long orderId) {
        Order order = orders.findByIdAndUserIdForUpdate(orderId, userId)
                .orElseThrow(() -> ApiException.notFound("Order"));
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.EXPIRED) {
            throw ApiException.conflict("This order is already cancelled");
        }
        if (!order.isCancellableBy(Instant.now())) {
            throw ApiException.conflict("Orders can only be cancelled within 48 hours of being placed");
        }
        boolean wasPaid = order.getStatus() == OrderStatus.PAID;
        if (wasPaid) {
            gateway.refund(order);
        } else {
            gateway.cancelPending(order);
        }
        release(order, wasPaid);
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(Instant.now());
        return OrderResponse.from(order);
    }

    /** Releases the reservation of an order whose payment was never completed. Called by the expiry job. */
    @Transactional
    public void expire(Long orderId) {
        Order order = orders.findByIdForUpdate(orderId).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            return;
        }
        gateway.cancelPending(order);
        release(order, false);
        order.setStatus(OrderStatus.EXPIRED);
        order.setCancelledAt(Instant.now());
        log.info("Expired unpaid order {}", orderId);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(Long userId) {
        return orders.findByUserIdOrderByIdDesc(userId).stream().map(OrderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long userId, Long orderId) {
        return orders.findByIdAndUserId(orderId, userId).map(OrderResponse::from)
                .orElseThrow(() -> ApiException.notFound("Order"));
    }

    /** "Buy it again": puts the items of a past order back into the cart. */
    @Transactional
    public CartResponse buyAgain(Long userId, Long orderId) {
        Order order = orders.findByIdAndUserId(orderId, userId).orElseThrow(() -> ApiException.notFound("Order"));
        for (OrderItem item : order.getItems()) {
            cartService.addAvailable(userId, item.getBook(), item.getQuantity());
        }
        return cartService.get(userId);
    }

    /** Puts stock and gift points back. For paid orders the points earned by the order are taken back too. */
    private void release(Order order, boolean wasPaid) {
        User user = users.findByIdForUpdate(order.getUser().getId()).orElseThrow();
        int points = user.getGiftPoints() + order.getPointsRedeemed();
        if (wasPaid) {
            points = Math.max(0, points - order.getPointsEarned());
        }
        user.setGiftPoints(points);

        Map<Long, Integer> quantities = order.getItems().stream()
                .collect(Collectors.toMap(i -> i.getBook().getId(), OrderItem::getQuantity, Integer::sum));
        for (Book book : books.findAllForUpdate(quantities.keySet())) {
            book.setStock(book.getStock() + quantities.get(book.getId()));
        }
    }

    private String publishableKey() {
        return gateway.provider() == PaymentProvider.STRIPE ? props.payment().stripe().publishableKey() : null;
    }
}
