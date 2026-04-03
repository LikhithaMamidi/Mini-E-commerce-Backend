package com.ecommerce.order.client;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

public class FeignClientConfig {

    @Bean
    public RequestInterceptor internalApiKeyInterceptor(
            @Value("${app.internal.api-key}") String internalApiKey) {
        return requestTemplate -> requestTemplate.header("X-Internal-Key", internalApiKey);
    }
}
