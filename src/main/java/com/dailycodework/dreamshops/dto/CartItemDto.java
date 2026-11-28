package com.dailycodework.dreamshops.dto;

import java.math.BigDecimal;

public record CartItemDto(
        Long itemId,
        Long productId,
        String productName,
        String brand,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal totalPrice) {
}
