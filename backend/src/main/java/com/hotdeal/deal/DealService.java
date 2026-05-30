package com.hotdeal.deal;

import com.hotdeal.common.ApiException;
import com.hotdeal.deal.DealDtos.DealMetricsResponse;
import com.hotdeal.deal.DealDtos.DealResponse;
import com.hotdeal.inventory.InventoryService;
import com.hotdeal.order.OrderRepository;
import com.hotdeal.order.OrderStatus;
import com.hotdeal.product.Product;
import com.hotdeal.product.ProductService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DealService {
    private final DealRepository dealRepository;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final OrderRepository orderRepository;

    public DealService(
            DealRepository dealRepository,
            ProductService productService,
            InventoryService inventoryService,
            OrderRepository orderRepository
    ) {
        this.dealRepository = dealRepository;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public Deal create(Long productId, BigDecimal dealPrice, int totalStock, Instant startsAt, Instant endsAt) {
        if (!endsAt.isAfter(startsAt)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "endsAt must be after startsAt");
        }
        Product product = productService.get(productId);
        return dealRepository.save(new Deal(product, dealPrice, totalStock, startsAt, endsAt));
    }

    @Transactional
    public Deal open(Long dealId) {
        Deal deal = get(dealId);
        deal.open();
        int availableStock = deal.getTotalStock() - deal.getSoldCount();
        inventoryService.loadDealStock(deal.getId(), availableStock);
        return deal;
    }

    @Transactional(readOnly = true)
    public List<DealResponse> openDeals() {
        Instant now = Instant.now();
        return dealRepository.findByStatusAndStartsAtLessThanEqualAndEndsAtGreaterThanOrderByStartsAtDesc(
                        DealStatus.OPEN,
                        now,
                        now
                )
                .stream()
                .map(deal -> DealResponse.from(deal, inventoryService.remainingStock(deal.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public Deal get(Long dealId) {
        return dealRepository.findById(dealId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Deal not found"));
    }

    @Transactional(readOnly = true)
    public DealResponse getResponse(Long dealId) {
        Deal deal = get(dealId);
        return DealResponse.from(deal, inventoryService.remainingStock(deal.getId()));
    }

    @Transactional(readOnly = true)
    public DealMetricsResponse metrics(Long dealId) {
        Deal deal = get(dealId);
        return new DealMetricsResponse(
                dealId,
                inventoryService.requestCount(dealId),
                orderRepository.countByDealId(dealId),
                orderRepository.countByDealIdAndStatus(dealId, OrderStatus.PENDING_PAYMENT),
                orderRepository.countByDealIdAndStatus(dealId, OrderStatus.PAID),
                orderRepository.countByDealIdAndStatus(dealId, OrderStatus.PAYMENT_FAILED),
                orderRepository.countByDealIdAndStatus(dealId, OrderStatus.CANCELED),
                orderRepository.countByDealIdAndStatus(dealId, OrderStatus.EXPIRED),
                inventoryService.remainingStock(dealId),
                deal.getSoldCount(),
                deal.getTotalStock()
        );
    }
}
