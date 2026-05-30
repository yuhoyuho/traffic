package com.hotdeal.event;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "event_process_logs")
public class EventProcessLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String eventId;

    @Column(nullable = false)
    private String topic;

    @Column(nullable = false)
    private String consumerGroup;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProcessLogStatus status;

    @Column(columnDefinition = "text")
    private String errorMessage;

    @Column(nullable = false)
    private Instant processedAt;

    protected EventProcessLog() {
    }

    public EventProcessLog(String eventId, String topic, String consumerGroup, ProcessLogStatus status, String errorMessage) {
        this.eventId = eventId;
        this.topic = topic;
        this.consumerGroup = consumerGroup;
        this.status = status;
        this.errorMessage = errorMessage;
        this.processedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getEventId() {
        return eventId;
    }

    public String getTopic() {
        return topic;
    }

    public String getConsumerGroup() {
        return consumerGroup;
    }

    public ProcessLogStatus getStatus() {
        return status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }
}
