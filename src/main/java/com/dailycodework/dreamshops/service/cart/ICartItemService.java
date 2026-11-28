package com.dailycodework.dreamshops.service.cart;

import com.dailycodework.dreamshops.dto.CartDto;

public interface ICartItemService {
    CartDto addItemToCart(Long cartId, Long productId, int quantity);

    CartDto removeItemFromCart(Long cartId, Long productId);

    CartDto updateItemQuantity(Long cartId, Long productId, int quantity);
}
