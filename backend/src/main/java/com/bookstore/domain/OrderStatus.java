package com.bookstore.domain;

public enum OrderStatus {
    /** Stock and gift points are reserved; waiting for the payment to complete. */
    PENDING_PAYMENT,
    PAID,
    CANCELLED,
    /** Payment was not completed in time; reservation released. */
    EXPIRED
}
