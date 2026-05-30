package com.hotdeal.event.payload;

import java.time.Instant;

public record PaymentCompletedEvent(
        String eventId,
        Instant occurredAt,
        Long orderId,
        Long paymentId,
        boolean success,
        String failureReason
) {
}
