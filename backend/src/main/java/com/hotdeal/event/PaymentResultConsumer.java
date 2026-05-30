package com.hotdeal.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotdeal.event.payload.PaymentCompletedEvent;
import com.hotdeal.payment.PaymentService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentResultConsumer {
    private static final String CONSUMER_GROUP = "hotdeal-payment-result";

    private final ObjectMapper objectMapper;
    private final PaymentService paymentService;
    private final EventLogService eventLogService;

    public PaymentResultConsumer(ObjectMapper objectMapper, PaymentService paymentService, EventLogService eventLogService) {
        this.objectMapper = objectMapper;
        this.paymentService = paymentService;
        this.eventLogService = eventLogService;
    }

    @KafkaListener(topics = TopicNames.PAYMENT_COMPLETED, groupId = CONSUMER_GROUP)
    public void onPaymentCompleted(String payload) throws Exception {
        PaymentCompletedEvent event = objectMapper.readValue(payload, PaymentCompletedEvent.class);
        if (eventLogService.alreadyProcessed(event.eventId(), CONSUMER_GROUP)) {
            return;
        }
        try {
            paymentService.completePayment(event);
            eventLogService.success(event.eventId(), TopicNames.PAYMENT_COMPLETED, CONSUMER_GROUP);
        } catch (RuntimeException exception) {
            eventLogService.failure(event.eventId(), TopicNames.PAYMENT_COMPLETED, CONSUMER_GROUP, exception);
            throw exception;
        }
    }
}
