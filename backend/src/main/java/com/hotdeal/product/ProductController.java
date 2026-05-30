package com.hotdeal.product;

import com.hotdeal.product.ProductDtos.CreateProductRequest;
import com.hotdeal.product.ProductDtos.ProductResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping("/api/admin/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody CreateProductRequest request) {
        Product product = new Product(request.name(), request.description(), request.price());
        return ProductResponse.from(productService.create(product));
    }

    @GetMapping("/api/products")
    public List<ProductResponse> products() {
        return productService.activeProducts().stream().map(ProductResponse::from).toList();
    }

    @GetMapping("/api/products/{productId}")
    public ProductResponse get(@PathVariable Long productId) {
        return ProductResponse.from(productService.get(productId));
    }
}
