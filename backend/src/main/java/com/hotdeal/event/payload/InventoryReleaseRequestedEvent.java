package com.hotdeal.event.payload;

import java.time.Instant;

public record InventoryReleaseRequestedEvent(
        String eventId,
        Instant occurredAt,
        Long orderId,
        Long userId,
        Long dealId,
        int quantity,
        String reason
) {
}
