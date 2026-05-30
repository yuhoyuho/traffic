package com.hotdeal.payment;

import java.math.BigDecimal;
import java.time.Instant;

public final class PaymentDtos {
    private PaymentDtos() {
    }

    public record SimulatePaymentRequest(
            Boolean success,
            String failureReason
    ) {
    }

    public record PaymentResponse(
            Long paymentId,
            Long orderId,
            BigDecimal amount,
            PaymentStatus status,
            Instant requestedAt,
            Instant completedAt,
            String failureReason
    ) {
        public static PaymentResponse from(Payment payment) {
            return new PaymentResponse(
                    payment.getId(),
                    payment.getOrder().getId(),
                    payment.getAmount(),
                    payment.getStatus(),
                    payment.getRequestedAt(),
                    payment.getCompletedAt(),
                    payment.getFailureReason()
            );
        }
    }
}
