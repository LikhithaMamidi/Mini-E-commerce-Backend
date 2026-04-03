package com.ecommerce.order.client.dto;

public class StockAdjustmentDto {

    private Integer quantity;

    public StockAdjustmentDto() {
    }

    public StockAdjustmentDto(Integer quantity) {
        this.quantity = quantity;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
