package com.hotdeal.event;

import java.time.Instant;

public final class EventDtos {
    private EventDtos() {
    }

    public record EventLogResponse(
            Long id,
            String eventId,
            String topic,
            String consumerGroup,
            ProcessLogStatus status,
            String errorMessage,
            Instant processedAt
    ) {
        public static EventLogResponse from(EventProcessLog log) {
            return new EventLogResponse(
                    log.getId(),
                    log.getEventId(),
                    log.getTopic(),
                    log.getConsumerGroup(),
                    log.getStatus(),
                    log.getErrorMessage(),
                    log.getProcessedAt()
            );
        }
    }
}
