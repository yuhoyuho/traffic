package com.hotdeal.payment;

import com.hotdeal.payment.PaymentDtos.PaymentResponse;
import com.hotdeal.payment.PaymentDtos.SimulatePaymentRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/api/payments/{orderId}/simulate")
    public PaymentResponse simulate(@PathVariable Long orderId, @RequestBody(required = false) SimulatePaymentRequest request) {
        boolean success = request == null || request.success() == null || request.success();
        String failureReason = request == null ? null : request.failureReason();
        return PaymentResponse.from(paymentService.simulateManually(orderId, success, failureReason));
    }

    @GetMapping("/api/payments/{paymentId}")
    public PaymentResponse get(@PathVariable Long paymentId) {
        return PaymentResponse.from(paymentService.get(paymentId));
    }
}
