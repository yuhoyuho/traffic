package com.hotdeal.deal;

import com.hotdeal.product.ProductDtos.ProductResponse;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;

public final class DealDtos {
    private DealDtos() {
    }

    public record CreateDealRequest(
            @NotNull Long productId,
            @NotNull @DecimalMin("1.00") BigDecimal dealPrice,
            @Positive int totalStock,
            @NotNull Instant startsAt,
            @NotNull @Future Instant endsAt
    ) {
    }

    public record DealResponse(
            Long id,
            ProductResponse product,
            BigDecimal dealPrice,
            int totalStock,
            int soldCount,
            Long remainingStock,
            Instant startsAt,
            Instant endsAt,
            DealStatus status,
            Instant createdAt
    ) {
        public static DealResponse from(Deal deal, Long remainingStock) {
            return new DealResponse(
                    deal.getId(),
                    ProductResponse.from(deal.getProduct()),
                    deal.getDealPrice(),
                    deal.getTotalStock(),
                    deal.getSoldCount(),
                    remainingStock,
                    deal.getStartsAt(),
                    deal.getEndsAt(),
                    deal.getStatus(),
                    deal.getCreatedAt()
            );
        }
    }

    public record DealMetricsResponse(
            Long dealId,
            long requestCount,
            long totalOrders,
            long pendingOrders,
            long paidOrders,
            long failedOrders,
            long canceledOrders,
            long expiredOrders,
            Long remainingStock,
            int soldCount,
            int totalStock
    ) {
    }
}
