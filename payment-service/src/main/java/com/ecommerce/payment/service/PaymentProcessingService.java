package com.ecommerce.payment.service;

import com.ecommerce.payment.domain.Payment;
import com.ecommerce.payment.domain.PaymentStatus;
import com.ecommerce.payment.dto.PaymentProcessRequest;
import com.ecommerce.payment.dto.PaymentResponse;
import com.ecommerce.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.ThreadLocalRandom;

@Service
public class PaymentProcessingService {

    private static final Logger log = LoggerFactory.getLogger(PaymentProcessingService.class);

    private final PaymentRepository paymentRepository;
    private final double successRate;

    public PaymentProcessingService(
            PaymentRepository paymentRepository,
            @Value("${app.payment.simulated-success-rate:0.85}") double successRate) {
        this.paymentRepository = paymentRepository;
        this.successRate = successRate;
    }

    @Transactional
    public PaymentResponse process(PaymentProcessRequest request) {
        Payment payment = new Payment();
        payment.setOrderId(request.getOrderId());
        payment.setAmount(request.getAmount());
        payment.setPaymentMethod(request.getPaymentMethod());
        boolean success = ThreadLocalRandom.current().nextDouble() < successRate;
        payment.setStatus(success ? PaymentStatus.SUCCESS : PaymentStatus.FAILED);
        payment = paymentRepository.save(payment);
        log.info("Payment id={} orderId={} status={}", payment.getId(), payment.getOrderId(), payment.getStatus());
        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getByOrderId(Long orderId) {
        Payment p = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new com.ecommerce.payment.exception.NotFoundException("Payment not found for order " + orderId));
        return toResponse(p);
    }

    private static PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(
                p.getId(),
                p.getOrderId(),
                p.getAmount(),
                p.getStatus().name(),
                p.getPaymentMethod()
        );
    }
}
