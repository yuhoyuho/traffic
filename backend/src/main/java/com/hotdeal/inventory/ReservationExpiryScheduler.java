package com.hotdeal.inventory;

import com.hotdeal.order.OrderService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReservationExpiryScheduler {
    private final OrderService orderService;

    public ReservationExpiryScheduler(OrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedDelayString = "${hotdeal.reservation.expiry-check-delay:30000}")
    public void expireOverdueReservations() {
        orderService.expireOverdueReservations();
    }
}
