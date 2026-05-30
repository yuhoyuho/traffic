package com.hotdeal.payment;

import com.hotdeal.common.ApiException;
import com.hotdeal.event.KafkaEventPublisher;
import com.hotdeal.event.TopicNames;
import com.hotdeal.event.payload.InventoryReleaseRequestedEvent;
import com.hotdeal.event.payload.OrderCreatedEvent;
import com.hotdeal.event.payload.PaymentCompletedEvent;
import com.hotdeal.event.payload.PaymentRequestedEvent;
import com.hotdeal.inventory.InventoryReservation;
import com.hotdeal.inventory.InventoryReservationRepository;
import com.hotdeal.order.CustomerOrder;
import com.hotdeal.order.OrderRepository;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final InventoryReservationRepository reservationRepository;
    private final KafkaEventPublisher eventPublisher;
    private final double successRate;

    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            InventoryReservationRepository reservationRepository,
            KafkaEventPublisher eventPublisher,
            @Value("${hotdeal.payment.success-rate}") double successRate
    ) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.reservationRepository = reservationRepository;
        this.eventPublisher = eventPublisher;
        this.successRate = successRate;
    }

    @Transactional
    public void requestPayment(OrderCreatedEvent event) {
        CustomerOrder order = findOrder(event.orderId());
        if (!order.isPendingPayment()) {
            return;
        }
        Payment payment = paymentRepository.findByOrderId(order.getId())
                .orElseGet(() -> paymentRepository.save(new Payment(order)));
        eventPublisher.publishAfterCommit(
                TopicNames.PAYMENT_REQUESTED,
                "PAYMENT",
                payment.getId(),
                "PaymentRequested",
                new PaymentRequestedEvent(
                        UUID.randomUUID().toString(),
                        Instant.now(),
                        order.getId(),
                        payment.getId(),
                        payment.getAmount()
                )
        );
    }

    public void simulatePayment(PaymentRequestedEvent event) {
        boolean success = ThreadLocalRandom.current().nextDouble() < successRate;
        eventPublisher.publishAfterCommit(
                TopicNames.PAYMENT_COMPLETED,
                "PAYMENT",
                event.paymentId(),
                "PaymentCompleted",
                new PaymentCompletedEvent(
                        UUID.randomUUID().toString(),
                        Instant.now(),
                        event.orderId(),
                        event.paymentId(),
                        success,
                        success ? null : "SIMULATED_PAYMENT_FAILURE"
                )
        );
    }

    @Transactional
    public Payment completePayment(PaymentCompletedEvent event) {
        CustomerOrder order = findOrder(event.orderId());
        Payment payment = paymentRepository.findByOrderId(order.getId())
                .orElseGet(() -> paymentRepository.save(new Payment(order)));
        if (payment.isCompleted()) {
            return payment;
        }

        if (!order.isPendingPayment()) {
            payment.fail("ORDER_ALREADY_" + order.getStatus());
            return payment;
        }

        if (event.success()) {
            payment.succeed();
            order.markPaid();
            order.getDeal().increaseSoldCount(order.getQuantity());
            reservationRepository.findByOrderId(order.getId()).ifPresent(InventoryReservation::confirm);
        } else {
            payment.fail(event.failureReason() == null ? "PAYMENT_FAILED" : event.failureReason());
            order.markPaymentFailed();
            reservationRepository.findByOrderId(order.getId()).ifPresent(InventoryReservation::release);
            publishRelease(order, "PAYMENT_FAILED");
        }
        return payment;
    }

    @Transactional
    public Payment simulateManually(Long orderId, Boolean success, String failureReason) {
        CustomerOrder order = findOrder(orderId);
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseGet(() -> paymentRepository.save(new Payment(order)));
        return completePayment(new PaymentCompletedEvent(
                UUID.randomUUID().toString(),
                Instant.now(),
                orderId,
                payment.getId(),
                success == null || success,
                failureReason == null ? "MANUAL_PAYMENT_FAILURE" : failureReason
        ));
    }

    @Transactional(readOnly = true)
    public Payment get(Long paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found"));
    }

    private CustomerOrder findOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    private void publishRelease(CustomerOrder order, String reason) {
        eventPublisher.publishAfterCommit(
                TopicNames.INVENTORY_RELEASE_REQUESTED,
                "ORDER",
                order.getId(),
                "InventoryReleaseRequested",
                new InventoryReleaseRequestedEvent(
                        UUID.randomUUID().toString(),
                        Instant.now(),
                        order.getId(),
                        order.getUser().getId(),
                        order.getDeal().getId(),
                        order.getQuantity(),
                        reason
                )
        );
    }
}
