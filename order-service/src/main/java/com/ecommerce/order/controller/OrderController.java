package com.ecommerce.order.controller;

import com.ecommerce.common.security.JwtTokenProvider;
import com.ecommerce.order.dto.OrderResponseDto;
import com.ecommerce.order.dto.PlaceOrderRequest;
import com.ecommerce.order.exception.ValidationException;
import com.ecommerce.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Orders")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;
    private final JwtTokenProvider jwtTokenProvider;

    public OrderController(OrderService orderService, JwtTokenProvider jwtTokenProvider) {
        this.orderService = orderService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @PostMapping
    @Operation(summary = "Place order (reserves stock, processes payment)")
    public ResponseEntity<OrderResponseDto> place(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @Valid @RequestBody PlaceOrderRequest request) {
        Long userId = resolveUserId(authorization);
        OrderResponseDto created = orderService.placeOrder(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "List my orders")
    public ResponseEntity<List<OrderResponseDto>> myOrders(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        Long userId = resolveUserId(authorization);
        return ResponseEntity.ok(orderService.listForUser(userId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order by id")
    public ResponseEntity<OrderResponseDto> get(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @PathVariable Long id) {
        Long userId = resolveUserId(authorization);
        return ResponseEntity.ok(orderService.getByIdForUser(id, userId));
    }

    private Long resolveUserId(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ValidationException("Missing or invalid Authorization header");
        }
        String token = authorization.substring(7);
        Long userId = jwtTokenProvider.extractUserId(token);
        if (userId == null) {
            throw new ValidationException("Token missing user id claim");
        }
        return userId;
    }
}
