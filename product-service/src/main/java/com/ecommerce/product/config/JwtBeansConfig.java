package com.ecommerce.product.config;

import com.ecommerce.common.security.JwtProperties;
import com.ecommerce.common.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JwtBeansConfig {

    @Bean
    public JwtProperties jwtProperties(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms}") long expirationMs) {
        JwtProperties p = new JwtProperties();
        p.setSecret(secret);
        p.setExpirationMs(expirationMs);
        return p;
    }

    @Bean
    public JwtTokenProvider jwtTokenProvider(JwtProperties jwtProperties) {
        return new JwtTokenProvider(jwtProperties);
    }
}
