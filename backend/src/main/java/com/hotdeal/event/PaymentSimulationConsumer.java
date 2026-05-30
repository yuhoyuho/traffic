package com.hotdeal.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotdeal.event.payload.PaymentRequestedEvent;
import com.hotdeal.payment.PaymentService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentSimulationConsumer {
    private static final String CONSUMER_GROUP = "hotdeal-payment-simulator";

    private final ObjectMapper objectMapper;
    private final PaymentService paymentService;
    private final EventLogService eventLogService;

    public PaymentSimulationConsumer(ObjectMapper objectMapper, PaymentService paymentService, EventLogService eventLogService) {
        this.objectMapper = objectMapper;
        this.paymentService = paymentService;
        this.eventLogService = eventLogService;
    }

    @KafkaListener(topics = TopicNames.PAYMENT_REQUESTED, groupId = CONSUMER_GROUP)
    public void onPaymentRequested(String payload) throws Exception {
        PaymentRequestedEvent event = objectMapper.readValue(payload, PaymentRequestedEvent.class);
        if (eventLogService.alreadyProcessed(event.eventId(), CONSUMER_GROUP)) {
            return;
        }
        try {
            paymentService.simulatePayment(event);
            eventLogService.success(event.eventId(), TopicNames.PAYMENT_REQUESTED, CONSUMER_GROUP);
        } catch (RuntimeException exception) {
            eventLogService.failure(event.eventId(), TopicNames.PAYMENT_REQUESTED, CONSUMER_GROUP, exception);
            throw exception;
        }
    }
}
