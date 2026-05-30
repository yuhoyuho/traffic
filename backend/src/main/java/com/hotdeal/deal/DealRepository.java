package com.hotdeal.deal;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DealRepository extends JpaRepository<Deal, Long> {
    List<Deal> findByStatusAndStartsAtLessThanEqualAndEndsAtGreaterThanOrderByStartsAtDesc(
            DealStatus status,
            Instant startsAt,
            Instant endsAt
    );
}
