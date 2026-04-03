package com.ecommerce.order.service;

import com.ecommerce.order.client.PaymentClient;
import com.ecommerce.order.client.ProductClient;
import com.ecommerce.order.client.dto.PaymentProcessDto;
import com.ecommerce.order.client.dto.PaymentResultDto;
import com.ecommerce.order.client.dto.ProductSummaryDto;
import com.ecommerce.order.client.dto.StockAdjustmentDto;
import com.ecommerce.order.domain.OrderStatus;
import com.ecommerce.order.domain.ShopOrder;
import com.ecommerce.order.dto.OrderResponseDto;
import com.ecommerce.order.dto.PlaceOrderRequest;
import com.ecommerce.order.exception.NotFoundException;
import com.ecommerce.order.exception.ServiceUnavailableException;
import com.ecommerce.order.exception.ValidationException;
import com.ecommerce.order.mapper.OrderMapper;
import com.ecommerce.order.repository.OrderRepository;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final PaymentClient paymentClient;

    public OrderService(OrderRepository orderRepository,
                        ProductClient productClient,
                        PaymentClient paymentClient) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
        this.paymentClient = paymentClient;
    }

    @CircuitBreaker(name = "orderPipeline", fallbackMethod = "placeOrderFallback")
    @Transactional
    public OrderResponseDto placeOrder(Long userId, PlaceOrderRequest request) {
        ProductSummaryDto product = fetchProductOrThrow(request.getProductId());

        if (product.getStock() < request.getQuantity()) {
            throw new ValidationException("Insufficient stock for product " + request.getProductId());
        }

        BigDecimal total = product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity()));

        productClient.reserve(request.getProductId(), new StockAdjustmentDto(request.getQuantity()));

        ShopOrder order = new ShopOrder();
        order.setUserId(userId);
        order.setProductId(request.getProductId());
        order.setQuantity(request.getQuantity());
        order.setTotalPrice(total);
        order.setStatus(OrderStatus.PENDING);

        try {
            order = orderRepository.save(order);
        } catch (RuntimeException ex) {
            safeRelease(request.getProductId(), request.getQuantity());
            throw ex;
        }

        log.info("Order created id={} userId={} status=PENDING", order.getId(), userId);

        PaymentProcessDto payReq = new PaymentProcessDto();
        payReq.setOrderId(order.getId());
        payReq.setAmount(total);
        payReq.setPaymentMethod(request.getPaymentMethod());

        PaymentResultDto paymentResult;
        try {
            paymentResult = paymentClient.process(payReq);
        } catch (FeignException ex) {
            markOrderFailedAndRelease(order, request.getProductId(), request.getQuantity());
            throw new ServiceUnavailableException("Payment service error", ex);
        }

        if ("SUCCESS".equalsIgnoreCase(paymentResult.getStatus())) {
            order.setStatus(OrderStatus.CONFIRMED);
            order = orderRepository.save(order);
            log.info("Order confirmed id={}", order.getId());
        } else {
            rollbackStock(request.getProductId(), request.getQuantity());
            order.setStatus(OrderStatus.PAYMENT_FAILED);
            order = orderRepository.save(order);
            log.warn("Payment failed for order id={}", order.getId());
        }
        return OrderMapper.toDto(order);
    }

    private ProductSummaryDto fetchProductOrThrow(Long productId) {
        try {
            return productClient.getProduct(productId);
        } catch (FeignException e) {
            if (e.status() == 404) {
                throw new NotFoundException("Product not found: " + productId);
            }
            throw e;
        }
    }

    private void markOrderFailedAndRelease(ShopOrder order, Long productId, int quantity) {
        try {
            productClient.release(productId, new StockAdjustmentDto(quantity));
        } catch (Exception e) {
            log.error("Failed to release stock after payment error orderId={}", order.getId(), e);
        }
        order.setStatus(OrderStatus.PAYMENT_FAILED);
        orderRepository.save(order);
        log.warn("Order marked PAYMENT_FAILED after payment transport error id={}", order.getId());
    }

    private void safeRelease(Long productId, int quantity) {
        try {
            productClient.release(productId, new StockAdjustmentDto(quantity));
            log.info("Released stock after persist failure productId={}", productId);
        } catch (Exception e) {
            log.error("Failed to release stock productId={}", productId, e);
        }
    }

    @SuppressWarnings("unused")
    private OrderResponseDto placeOrderFallback(Long userId, PlaceOrderRequest request, Throwable t) {
        throw new ServiceUnavailableException(
                "Order placement temporarily unavailable. Please try again.", t);
    }

    private void rollbackStock(Long productId, int quantity) {
        productClient.release(productId, new StockAdjustmentDto(quantity));
    }

    @Transactional(readOnly = true)
    public List<OrderResponseDto> listForUser(Long userId) {
        return orderRepository.findByUserIdOrderByIdDesc(userId).stream()
                .map(OrderMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public OrderResponseDto getByIdForUser(Long orderId, Long userId) {
        ShopOrder order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        return OrderMapper.toDto(order);
    }
}
