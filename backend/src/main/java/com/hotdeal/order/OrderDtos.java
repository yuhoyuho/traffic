package com.hotdeal.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;

public final class OrderDtos {
    private OrderDtos() {
    }

    public record CreateOrderRequest(
            @NotNull Long userId,
            @Positive int quantity,
            @NotBlank String idempotencyKey
    ) {
    }

    public record OrderResponse(
            Long orderId,
            Long userId,
            Long dealId,
            int quantity,
            BigDecimal amount,
            OrderStatus orderStatus,
            Instant reservedUntil,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static OrderResponse from(CustomerOrder order) {
            return new OrderResponse(
                    order.getId(),
                    order.getUser().getId(),
                    order.getDeal().getId(),
                    order.getQuantity(),
                    order.getAmount(),
                    order.getStatus(),
                    order.getReservedUntil(),
                    order.getCreatedAt(),
                    order.getUpdatedAt()
            );
        }
    }

    public record OrderSummaryResponse(
            Long orderId,
            Long dealId,
            String productName,
            int quantity,
            BigDecimal amount,
            OrderStatus status,
            Instant reservedUntil,
            Instant createdAt
    ) {
        public static OrderSummaryResponse from(CustomerOrder order) {
            return new OrderSummaryResponse(
                    order.getId(),
                    order.getDeal().getId(),
                    order.getDeal().getProduct().getName(),
                    order.getQuantity(),
                    order.getAmount(),
                    order.getStatus(),
                    order.getReservedUntil(),
                    order.getCreatedAt()
            );
        }
    }
}
