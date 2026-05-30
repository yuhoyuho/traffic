package com.hotdeal.order;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {
    Optional<CustomerOrder> findByUserIdAndDealId(Long userId, Long dealId);

    Optional<CustomerOrder> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    List<CustomerOrder> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByDealId(Long dealId);

    long countByDealIdAndStatus(Long dealId, OrderStatus status);

    List<CustomerOrder> findTop50ByStatusAndReservedUntilBeforeOrderByReservedUntilAsc(OrderStatus status, Instant reservedUntil);
}
