package com.ecommerce.product.controller;

import com.ecommerce.product.dto.StockAdjustmentRequest;
import com.ecommerce.product.service.InternalApiService;
import com.ecommerce.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/internal/products")
@Tag(name = "Internal — Products")
public class InternalProductController {

    public static final String INTERNAL_KEY_HEADER = "X-Internal-Key";

    private final ProductService productService;
    private final InternalApiService internalApiService;

    public InternalProductController(ProductService productService, InternalApiService internalApiService) {
        this.productService = productService;
        this.internalApiService = internalApiService;
    }

    @PostMapping("/{id}/reserve")
    @Operation(summary = "Reserve stock (order service)")
    public ResponseEntity<Void> reserve(
            @RequestHeader(INTERNAL_KEY_HEADER) String internalKey,
            @PathVariable Long id,
            @Valid @RequestBody StockAdjustmentRequest request) {
        internalApiService.validateInternalKey(internalKey);
        productService.reserveStock(id, request.getQuantity());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/release")
    @Operation(summary = "Release stock rollback (order service)")
    public ResponseEntity<Void> release(
            @RequestHeader(INTERNAL_KEY_HEADER) String internalKey,
            @PathVariable Long id,
            @Valid @RequestBody StockAdjustmentRequest request) {
        internalApiService.validateInternalKey(internalKey);
        productService.releaseStock(id, request.getQuantity());
        return ResponseEntity.ok().build();
    }
}
