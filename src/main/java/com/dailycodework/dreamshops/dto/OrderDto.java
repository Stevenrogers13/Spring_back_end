package com.dailycodework.dreamshops.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderDto(
        Long id,
        Long userId,
        Instant orderDate,
        BigDecimal totalAmount,
        String status,
        List<OrderItemDto> items) {
}
