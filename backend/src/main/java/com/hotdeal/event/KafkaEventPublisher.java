package com.hotdeal.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class KafkaEventPublisher {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final OutboxEventRepository outboxEventRepository;

    public KafkaEventPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            OutboxEventRepository outboxEventRepository
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.outboxEventRepository = outboxEventRepository;
    }

    public void publishAfterCommit(String topic, String aggregateType, Long aggregateId, String eventType, Object payload) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publishNow(topic, aggregateType, aggregateId, eventType, payload);
                }
            });
            return;
        }
        publishNow(topic, aggregateType, aggregateId, eventType, payload);
    }

    public void publishNow(String topic, String aggregateType, Long aggregateId, String eventType, Object payload) {
        String json = toJson(payload);
        OutboxEvent event = outboxEventRepository.save(new OutboxEvent(aggregateType, aggregateId, eventType, json));
        try {
            kafkaTemplate.send(topic, String.valueOf(aggregateId), json);
            event.markPublished();
        } catch (RuntimeException exception) {
            event.markFailed();
            throw exception;
        }
        outboxEventRepository.save(event);
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize event payload", exception);
        }
    }
}
