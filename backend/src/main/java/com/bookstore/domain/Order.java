package com.bookstore.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    /** Customers may cancel a paid order within this window after placing it. */
    public static final Duration CANCELLATION_WINDOW = Duration.ofHours(48);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "points_redeemed", nullable = false)
    private int pointsRedeemed;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(name = "points_earned", nullable = false)
    private int pointsEarned;

    @Column(name = "ship_full_name", nullable = false)
    private String shipFullName;
    @Column(name = "ship_line1", nullable = false)
    private String shipLine1;
    @Column(name = "ship_line2")
    private String shipLine2;
    @Column(name = "ship_city", nullable = false)
    private String shipCity;
    @Column(name = "ship_state", nullable = false)
    private String shipState;
    @Column(name = "ship_postal_code", nullable = false)
    private String shipPostalCode;
    @Column(name = "ship_country", nullable = false)
    private String shipCountry;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_provider")
    private PaymentProvider paymentProvider;

    @Column(name = "payment_reference")
    private String paymentReference;

    @Column(name = "payment_method_detail")
    private String paymentMethodDetail;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "estimated_delivery", nullable = false)
    private LocalDate estimatedDelivery;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {
    }

    public Order(User user, Address address, BigDecimal subtotal, int pointsRedeemed, BigDecimal discount,
                 BigDecimal total, int pointsEarned, LocalDate estimatedDelivery) {
        this.user = user;
        this.shipFullName = address.getFullName();
        this.shipLine1 = address.getLine1();
        this.shipLine2 = address.getLine2();
        this.shipCity = address.getCity();
        this.shipState = address.getState();
        this.shipPostalCode = address.getPostalCode();
        this.shipCountry = address.getCountry();
        this.subtotal = subtotal;
        this.pointsRedeemed = pointsRedeemed;
        this.discount = discount;
        this.total = total;
        this.pointsEarned = pointsEarned;
        this.estimatedDelivery = estimatedDelivery;
    }

    public boolean isCancellableBy(Instant now) {
        return status == OrderStatus.PENDING_PAYMENT
                || (status == OrderStatus.PAID && now.isBefore(createdAt.plus(CANCELLATION_WINDOW)));
    }

    public Instant cancellableUntil() {
        return status == OrderStatus.PAID ? createdAt.plus(CANCELLATION_WINDOW) : null;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public BigDecimal getSubtotal() { return subtotal; }
    public int getPointsRedeemed() { return pointsRedeemed; }
    public BigDecimal getDiscount() { return discount; }
    public BigDecimal getTotal() { return total; }
    public int getPointsEarned() { return pointsEarned; }
    public String getShipFullName() { return shipFullName; }
    public String getShipLine1() { return shipLine1; }
    public String getShipLine2() { return shipLine2; }
    public String getShipCity() { return shipCity; }
    public String getShipState() { return shipState; }
    public String getShipPostalCode() { return shipPostalCode; }
    public String getShipCountry() { return shipCountry; }
    public PaymentProvider getPaymentProvider() { return paymentProvider; }
    public void setPaymentProvider(PaymentProvider paymentProvider) { this.paymentProvider = paymentProvider; }
    public String getPaymentReference() { return paymentReference; }
    public void setPaymentReference(String paymentReference) { this.paymentReference = paymentReference; }
    public String getPaymentMethodDetail() { return paymentMethodDetail; }
    public void setPaymentMethodDetail(String paymentMethodDetail) { this.paymentMethodDetail = paymentMethodDetail; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPaidAt() { return paidAt; }
    public void setPaidAt(Instant paidAt) { this.paidAt = paidAt; }
    public Instant getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(Instant cancelledAt) { this.cancelledAt = cancelledAt; }
    public LocalDate getEstimatedDelivery() { return estimatedDelivery; }
    public List<OrderItem> getItems() { return items; }
}
