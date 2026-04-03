package com.ecommerce.product.service;

import com.ecommerce.product.domain.Product;
import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.exception.NotFoundException;
import com.ecommerce.product.exception.ValidationException;
import com.ecommerce.product.mapper.ProductMapper;
import com.ecommerce.product.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
                .map(ProductMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Cacheable(value = "productsById", key = "#id")
    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
        return ProductMapper.toResponse(p);
    }

    @Transactional(readOnly = true)
    public Product getEntityById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> search(String q) {
        if (q == null || q.isBlank()) {
            return findAll();
        }
        return productRepository.search(q.trim()).stream()
                .map(ProductMapper::toResponse)
                .collect(Collectors.toList());
    }

    @CacheEvict(value = "productsById", allEntries = true)
    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product p = new Product();
        applyRequest(p, request);
        p = productRepository.save(p);
        log.info("Created product id={}", p.getId());
        return ProductMapper.toResponse(p);
    }

    @CacheEvict(value = "productsById", key = "#id")
    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
        applyRequest(p, request);
        p = productRepository.save(p);
        log.info("Updated product id={}", id);
        return ProductMapper.toResponse(p);
    }

    @CacheEvict(value = "productsById", key = "#id")
    @Transactional
    public void delete(Long id) {
        if (!productRepository.existsById(id)) {
            throw new NotFoundException("Product not found: " + id);
        }
        productRepository.deleteById(id);
        log.info("Deleted product id={}", id);
    }

    @CacheEvict(value = "productsById", key = "#productId")
    @Transactional
    public void reserveStock(Long productId, int quantity) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product not found: " + productId));
        if (p.getStock() < quantity) {
            throw new ValidationException("Insufficient stock for product " + productId);
        }
        p.setStock(p.getStock() - quantity);
        productRepository.save(p);
        log.info("Reserved stock productId={} qty={}", productId, quantity);
    }

    @CacheEvict(value = "productsById", key = "#productId")
    @Transactional
    public void releaseStock(Long productId, int quantity) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product not found: " + productId));
        p.setStock(p.getStock() + quantity);
        productRepository.save(p);
        log.info("Released stock productId={} qty={}", productId, quantity);
    }

    private void applyRequest(Product p, ProductRequest request) {
        p.setName(request.getName());
        p.setDescription(request.getDescription());
        p.setPrice(request.getPrice());
        p.setStock(request.getStock() != null ? request.getStock() : 0);
    }
}
