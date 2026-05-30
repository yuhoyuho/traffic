package com.hotdeal.product;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class ProductDtos {
    private ProductDtos() {
    }

    public record CreateProductRequest(
            @NotBlank String name,
            @NotBlank String description,
            @NotNull @DecimalMin("1.00") BigDecimal price
    ) {
    }

    public record ProductResponse(
            Long id,
            String name,
            String description,
            BigDecimal price,
            ProductStatus status,
            Instant createdAt
    ) {
        public static ProductResponse from(Product product) {
            return new ProductResponse(
                    product.getId(),
                    product.getName(),
                    product.getDescription(),
                    product.getPrice(),
                    product.getStatus(),
                    product.getCreatedAt()
            );
        }
    }
}
