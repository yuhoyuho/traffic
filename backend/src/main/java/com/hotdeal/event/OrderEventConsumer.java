package com.hotdeal.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotdeal.event.payload.OrderCreatedEvent;
import com.hotdeal.payment.PaymentService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConsumer {
    private static final String CONSUMER_GROUP = "hotdeal-payment-router";

    private final ObjectMapper objectMapper;
    private final PaymentService paymentService;
    private final EventLogService eventLogService;

    public OrderEventConsumer(ObjectMapper objectMapper, PaymentService paymentService, EventLogService eventLogService) {
        this.objectMapper = objectMapper;
        this.paymentService = paymentService;
        this.eventLogService = eventLogService;
    }

    @KafkaListener(topics = TopicNames.ORDER_CREATED, groupId = CONSUMER_GROUP)
    public void onOrderCreated(String payload) throws Exception {
        OrderCreatedEvent event = objectMapper.readValue(payload, OrderCreatedEvent.class);
        if (eventLogService.alreadyProcessed(event.eventId(), CONSUMER_GROUP)) {
            return;
        }
        try {
            paymentService.requestPayment(event);
            eventLogService.success(event.eventId(), TopicNames.ORDER_CREATED, CONSUMER_GROUP);
        } catch (RuntimeException exception) {
            eventLogService.failure(event.eventId(), TopicNames.ORDER_CREATED, CONSUMER_GROUP, exception);
            throw exception;
        }
    }
}
