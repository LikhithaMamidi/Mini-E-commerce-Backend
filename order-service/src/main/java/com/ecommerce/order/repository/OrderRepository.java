package com.ecommerce.order.repository;

import com.ecommerce.order.domain.ShopOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<ShopOrder, Long> {

    List<ShopOrder> findByUserIdOrderByIdDesc(Long userId);

    Optional<ShopOrder> findByIdAndUserId(Long id, Long userId);
}
