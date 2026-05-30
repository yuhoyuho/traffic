package com.hotdeal.event.payload;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderCreatedEvent(
        String eventId,
        Instant occurredAt,
        Long orderId,
        Long userId,
        Long dealId,
        int quantity,
        BigDecimal amount
) {
}
