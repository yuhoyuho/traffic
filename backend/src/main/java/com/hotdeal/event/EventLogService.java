package com.hotdeal.event;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventLogService {
    private final EventProcessLogRepository repository;

    public EventLogService(EventProcessLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public boolean alreadyProcessed(String eventId, String consumerGroup) {
        return repository.existsByEventIdAndConsumerGroupAndStatus(eventId, consumerGroup, ProcessLogStatus.SUCCESS);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void success(String eventId, String topic, String consumerGroup) {
        repository.save(new EventProcessLog(eventId, topic, consumerGroup, ProcessLogStatus.SUCCESS, null));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failure(String eventId, String topic, String consumerGroup, Exception exception) {
        repository.save(new EventProcessLog(eventId, topic, consumerGroup, ProcessLogStatus.FAILED, exception.getMessage()));
    }

    @Transactional(readOnly = true)
    public List<EventDtos.EventLogResponse> recentLogs() {
        return repository.findTop100ByOrderByProcessedAtDesc().stream()
                .map(EventDtos.EventLogResponse::from)
                .toList();
    }
}
