package com.bookstore.service;

import com.bookstore.config.AppProperties;
import com.bookstore.domain.OrderStatus;
import com.bookstore.repo.OrderRepository;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Releases stock and gift points reserved by orders that were never paid. */
@Component
public class OrderExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(OrderExpiryJob.class);

    private final OrderRepository orders;
    private final OrderService orderService;
    private final AppProperties props;

    public OrderExpiryJob(OrderRepository orders, OrderService orderService, AppProperties props) {
        this.orders = orders;
        this.orderService = orderService;
        this.props = props;
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void expireUnpaidOrders() {
        Instant cutoff = Instant.now().minus(Duration.ofMinutes(props.payment().pendingOrderTtlMinutes()));
        for (Long id : orders.findIdsByStatusCreatedBefore(OrderStatus.PENDING_PAYMENT, cutoff)) {
            try {
                orderService.expire(id);
            } catch (RuntimeException e) {
                log.error("Failed to expire order {}", id, e);
            }
        }
    }
}
