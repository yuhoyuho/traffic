package com.hotdeal.order;

import com.hotdeal.order.OrderDtos.CreateOrderRequest;
import com.hotdeal.order.OrderDtos.OrderResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/api/deals/{dealId}/orders")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public OrderResponse create(@PathVariable Long dealId, @Valid @RequestBody CreateOrderRequest request) {
        return orderService.createOrder(dealId, request);
    }

    @GetMapping("/api/orders/{orderId}")
    public OrderResponse get(@PathVariable Long orderId) {
        return orderService.getOrder(orderId);
    }

    @PostMapping("/api/orders/{orderId}/cancel")
    public OrderResponse cancel(@PathVariable Long orderId) {
        return orderService.cancel(orderId);
    }
}
