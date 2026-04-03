package com.ecommerce.product.service;

import com.ecommerce.product.exception.ForbiddenException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class InternalApiService {

    private final String expectedKey;

    public InternalApiService(@Value("${app.internal.api-key}") String expectedKey) {
        this.expectedKey = expectedKey;
    }

    public void validateInternalKey(String provided) {
        if (provided == null || !expectedKey.equals(provided)) {
            throw new ForbiddenException("Invalid internal API key");
        }
    }
}
