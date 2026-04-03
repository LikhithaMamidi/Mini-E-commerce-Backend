package com.ecommerce.order.mapper;

import com.ecommerce.order.domain.ShopOrder;
import com.ecommerce.order.dto.OrderResponseDto;

public final class OrderMapper {

    private OrderMapper() {
    }

    public static OrderResponseDto toDto(ShopOrder o) {
        if (o == null) {
            return null;
        }
        return new OrderResponseDto(
                o.getId(),
                o.getUserId(),
                o.getProductId(),
                o.getQuantity(),
                o.getTotalPrice(),
                o.getStatus().name()
        );
    }
}
