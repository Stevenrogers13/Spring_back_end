package com.dailycodework.dreamshops.service.cart;

import com.dailycodework.dreamshops.dto.CartDto;

import java.math.BigDecimal;

public interface ICartService {
    CartDto getCart(Long id);

    void clearCart(Long id);

    BigDecimal getTotalPrice(Long id);

    /** Returns the user's cart, creating an empty one on first use. */
    CartDto getCartByUserId(Long userId);

    Long getOrCreateCartId(Long userId);
}
