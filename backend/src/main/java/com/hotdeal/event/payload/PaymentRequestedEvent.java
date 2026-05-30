package com.hotdeal.event.payload;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentRequestedEvent(
        String eventId,
        Instant occurredAt,
        Long orderId,
        Long paymentId,
        BigDecimal amount
) {
}
