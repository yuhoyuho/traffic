package com.hotdeal.event;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EventProcessLogRepository extends JpaRepository<EventProcessLog, Long> {
    boolean existsByEventIdAndConsumerGroupAndStatus(String eventId, String consumerGroup, ProcessLogStatus status);

    List<EventProcessLog> findTop100ByOrderByProcessedAtDesc();
}
