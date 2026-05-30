package com.hotdeal.deal;

import com.hotdeal.product.Product;
import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "deals")
public class Deal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal dealPrice;

    @Column(nullable = false)
    private int totalStock;

    @Column(nullable = false)
    private int soldCount;

    @Column(nullable = false)
    private Instant startsAt;

    @Column(nullable = false)
    private Instant endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DealStatus status = DealStatus.DRAFT;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Deal() {
    }

    public Deal(Product product, BigDecimal dealPrice, int totalStock, Instant startsAt, Instant endsAt) {
        this.product = product;
        this.dealPrice = dealPrice;
        this.totalStock = totalStock;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }

    @PrePersist
    void prePersist() {
        createdAt = Instant.now();
    }

    public void open() {
        status = DealStatus.OPEN;
    }

    public void increaseSoldCount(int quantity) {
        soldCount += quantity;
    }

    public boolean isPurchasable(Instant now) {
        return status == DealStatus.OPEN && !startsAt.isAfter(now) && endsAt.isAfter(now);
    }

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public BigDecimal getDealPrice() {
        return dealPrice;
    }

    public int getTotalStock() {
        return totalStock;
    }

    public int getSoldCount() {
        return soldCount;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public DealStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
