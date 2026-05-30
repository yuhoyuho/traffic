package com.hotdeal.payment;

import com.hotdeal.order.CustomerOrder;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments")
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private CustomerOrder order;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status = PaymentStatus.REQUESTED;

    @Column(nullable = false)
    private Instant requestedAt;

    private Instant completedAt;

    private String failureReason;

    protected Payment() {
    }

    public Payment(CustomerOrder order) {
        this.order = order;
        this.amount = order.getAmount();
        this.requestedAt = Instant.now();
    }

    public void succeed() {
        status = PaymentStatus.SUCCESS;
        completedAt = Instant.now();
        failureReason = null;
    }

    public void fail(String reason) {
        status = PaymentStatus.FAILED;
        completedAt = Instant.now();
        failureReason = reason;
    }

    public boolean isCompleted() {
        return status == PaymentStatus.SUCCESS || status == PaymentStatus.FAILED;
    }

    public Long getId() {
        return id;
    }

    public CustomerOrder getOrder() {
        return order;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public String getFailureReason() {
        return failureReason;
    }
}
