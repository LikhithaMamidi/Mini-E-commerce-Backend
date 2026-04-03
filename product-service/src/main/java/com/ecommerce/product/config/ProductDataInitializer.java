package com.ecommerce.product.config;

import com.ecommerce.product.domain.Product;
import com.ecommerce.product.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Configuration
public class ProductDataInitializer {

    private static final Logger log = LoggerFactory.getLogger(ProductDataInitializer.class);

    @Bean
    public ApplicationRunner seedDemoProducts(ProductRepository productRepository) {
        return args -> {
            if (productRepository.count() > 0) {
                return;
            }
            Product p1 = new Product();
            p1.setName("Wireless Mouse");
            p1.setDescription("Ergonomic wireless mouse");
            p1.setPrice(new BigDecimal("29.99"));
            p1.setStock(100);
            productRepository.save(p1);

            Product p2 = new Product();
            p2.setName("USB-C Hub");
            p2.setDescription("7-in-1 USB-C hub");
            p2.setPrice(new BigDecimal("49.50"));
            p2.setStock(40);
            productRepository.save(p2);

            log.info("Seeded demo products");
        };
    }
}
