package com.ecommerce.order.client;

import com.ecommerce.order.client.dto.PaymentProcessDto;
import com.ecommerce.order.client.dto.PaymentResultDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "PAYMENT-SERVICE", configuration = FeignClientConfig.class)
public interface PaymentClient {

    @PostMapping("/api/v1/internal/payments/process")
    PaymentResultDto process(@RequestBody PaymentProcessDto body);
}
