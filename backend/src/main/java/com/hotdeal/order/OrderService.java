package com.hotdeal.order;

import com.hotdeal.common.ApiException;
import com.hotdeal.deal.Deal;
import com.hotdeal.deal.DealService;
import com.hotdeal.event.KafkaEventPublisher;
import com.hotdeal.event.TopicNames;
import com.hotdeal.event.payload.InventoryReleaseRequestedEvent;
import com.hotdeal.event.payload.OrderCreatedEvent;
import com.hotdeal.inventory.InventoryReservation;
import com.hotdeal.inventory.InventoryReservationRepository;
import com.hotdeal.inventory.InventoryService;
import com.hotdeal.inventory.InventoryService.ReserveResult;
import com.hotdeal.user.UserAccount;
import com.hotdeal.user.UserService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final OrderRepository orderRepository;
    private final InventoryReservationRepository reservationRepository;
    private final UserService userService;
    private final DealService dealService;
    private final InventoryService inventoryService;
    private final KafkaEventPublisher eventPublisher;

    public OrderService(
            OrderRepository orderRepository,
            InventoryReservationRepository reservationRepository,
            UserService userService,
            DealService dealService,
            InventoryService inventoryService,
            KafkaEventPublisher eventPublisher
    ) {
        this.orderRepository = orderRepository;
        this.reservationRepository = reservationRepository;
        this.userService = userService;
        this.dealService = dealService;
        this.inventoryService = inventoryService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public OrderDtos.OrderResponse createOrder(Long dealId, OrderDtos.CreateOrderRequest request) {
        inventoryService.recordOrderAttempt(dealId);
        inventoryService.enforceUserRateLimit(request.userId());

        UserAccount user = userService.get(request.userId());
        Deal deal = dealService.get(dealId);
        Instant now = Instant.now();
        if (!deal.isPurchasable(now)) {
            throw new ApiException(HttpStatus.CONFLICT, "Deal is not open for purchase");
        }

        orderRepository.findByUserIdAndDealId(user.getId(), dealId)
                .ifPresent(existing -> {
                    throw new ApiException(HttpStatus.CONFLICT, "User already has an order for this deal");
                });

        ReserveResult reserveResult = inventoryService.reserve(dealId, user.getId(), request.quantity(), request.idempotencyKey());
        if (reserveResult == ReserveResult.SOLD_OUT) {
            throw new ApiException(HttpStatus.CONFLICT, "Deal stock is sold out");
        }
        if (reserveResult == ReserveResult.DEAL_NOT_OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "Deal stock has not been loaded into Redis");
        }
        if (reserveResult == ReserveResult.DUPLICATE_BUYER) {
            throw new ApiException(HttpStatus.CONFLICT, "User is already participating in this deal");
        }
        if (reserveResult == ReserveResult.DUPLICATE_IDEMPOTENCY_KEY) {
            return orderRepository.findByUserIdAndIdempotencyKey(user.getId(), request.idempotencyKey())
                    .map(OrderDtos.OrderResponse::from)
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "Identical request is already being processed"));
        }

        Instant reservedUntil = now.plus(inventoryService.reservationTtl());
        BigDecimal amount = deal.getDealPrice().multiply(BigDecimal.valueOf(request.quantity()));
        CustomerOrder order = orderRepository.saveAndFlush(
                new CustomerOrder(user, deal, request.quantity(), amount, request.idempotencyKey(), reservedUntil)
        );
        reservationRepository.save(new InventoryReservation(order, deal, user, request.quantity(), reservedUntil));
        inventoryService.rememberReservation(order.getId(), dealId, user.getId(), request.quantity(), reservedUntil);

        eventPublisher.publishAfterCommit(
                TopicNames.ORDER_CREATED,
                "ORDER",
                order.getId(),
                "OrderCreated",
                new OrderCreatedEvent(
                        UUID.randomUUID().toString(),
                        Instant.now(),
                        order.getId(),
                        user.getId(),
                        dealId,
                        request.quantity(),
                        amount
                )
        );
        return OrderDtos.OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public OrderDtos.OrderResponse getOrder(Long orderId) {
        return OrderDtos.OrderResponse.from(findOrder(orderId));
    }

    @Transactional(readOnly = true)
    public List<OrderDtos.OrderSummaryResponse> getUserOrders(Long userId) {
        userService.get(userId);
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(OrderDtos.OrderSummaryResponse::from)
                .toList();
    }

    @Transactional
    public OrderDtos.OrderResponse cancel(Long orderId) {
        CustomerOrder order = findOrder(orderId);
        if (!order.isPendingPayment()) {
            throw new ApiException(HttpStatus.CONFLICT, "Only pending orders can be canceled");
        }
        order.markCanceled();
        reservationRepository.findByOrderId(orderId).ifPresent(InventoryReservation::release);
        publishRelease(order, "ORDER_CANCELED");
        return OrderDtos.OrderResponse.from(order);
    }

    @Transactional
    public int expireOverdueReservations() {
        List<CustomerOrder> orders = orderRepository.findTop50ByStatusAndReservedUntilBeforeOrderByReservedUntilAsc(
                OrderStatus.PENDING_PAYMENT,
                Instant.now()
        );
        for (CustomerOrder order : orders) {
            order.markExpired();
            reservationRepository.findByOrderId(order.getId()).ifPresent(InventoryReservation::expire);
            publishRelease(order, "RESERVATION_EXPIRED");
        }
        return orders.size();
    }

    @Transactional(readOnly = true)
    public CustomerOrder findOrder(Long orderId) {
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
