package com.ecommerce.order.client;

import com.ecommerce.order.client.dto.ProductSummaryDto;
import com.ecommerce.order.client.dto.StockAdjustmentDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "PRODUCT-SERVICE", configuration = FeignClientConfig.class)
public interface ProductClient {

    @GetMapping("/api/v1/products/{id}")
    ProductSummaryDto getProduct(@PathVariable("id") Long id);

    @PostMapping("/api/v1/internal/products/{id}/reserve")
    void reserve(@PathVariable("id") Long id, @RequestBody StockAdjustmentDto body);

    @PostMapping("/api/v1/internal/products/{id}/release")
    void release(@PathVariable("id") Long id, @RequestBody StockAdjustmentDto body);
}
