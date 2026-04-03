package com.ecommerce.payment.controller;

import com.ecommerce.payment.dto.PaymentProcessRequest;
import com.ecommerce.payment.dto.PaymentResponse;
import com.ecommerce.payment.service.InternalApiService;
import com.ecommerce.payment.service.PaymentProcessingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/internal/payments")
@Tag(name = "Internal — Payments")
public class InternalPaymentController {

    public static final String INTERNAL_KEY_HEADER = "X-Internal-Key";

    private final PaymentProcessingService paymentProcessingService;
    private final InternalApiService internalApiService;

    public InternalPaymentController(PaymentProcessingService paymentProcessingService,
                                     InternalApiService internalApiService) {
        this.paymentProcessingService = paymentProcessingService;
        this.internalApiService = internalApiService;
    }

    @PostMapping("/process")
    @Operation(summary = "Simulate payment processing (order service)")
    public ResponseEntity<PaymentResponse> process(
            @RequestHeader(INTERNAL_KEY_HEADER) String internalKey,
            @Valid @RequestBody PaymentProcessRequest request) {
        internalApiService.validateInternalKey(internalKey);
        return ResponseEntity.ok(paymentProcessingService.process(request));
    }

    @GetMapping("/by-order/{orderId}")
    @Operation(summary = "Get payment by order id (internal)")
    public ResponseEntity<PaymentResponse> byOrder(
            @RequestHeader(INTERNAL_KEY_HEADER) String internalKey,
            @PathVariable Long orderId) {
        internalApiService.validateInternalKey(internalKey);
        return ResponseEntity.ok(paymentProcessingService.getByOrderId(orderId));
    }
}
