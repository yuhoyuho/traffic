package com.hotdeal.deal;

import com.hotdeal.deal.DealDtos.CreateDealRequest;
import com.hotdeal.deal.DealDtos.DealMetricsResponse;
import com.hotdeal.deal.DealDtos.DealResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DealController {
    private final DealService dealService;

    public DealController(DealService dealService) {
        this.dealService = dealService;
    }

    @PostMapping("/api/admin/deals")
    @ResponseStatus(HttpStatus.CREATED)
    public DealResponse create(@Valid @RequestBody CreateDealRequest request) {
        Deal deal = dealService.create(
                request.productId(),
                request.dealPrice(),
                request.totalStock(),
                request.startsAt(),
                request.endsAt()
        );
        return DealResponse.from(deal, null);
    }

    @PostMapping("/api/admin/deals/{dealId}/open")
    public DealResponse open(@PathVariable Long dealId) {
        Deal deal = dealService.open(dealId);
        return dealService.getResponse(deal.getId());
    }

    @GetMapping("/api/deals")
    public List<DealResponse> deals() {
        return dealService.openDeals();
    }

    @GetMapping("/api/deals/{dealId}")
    public DealResponse get(@PathVariable Long dealId) {
        return dealService.getResponse(dealId);
    }

    @GetMapping("/api/admin/deals/{dealId}/metrics")
    public DealMetricsResponse metrics(@PathVariable Long dealId) {
        return dealService.metrics(dealId);
    }
}
