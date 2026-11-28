package com.dailycodework.dreamshops.service.cart;

import com.dailycodework.dreamshops.dto.CartDto;
import com.dailycodework.dreamshops.exceptions.ResourceNotFoundException;
import com.dailycodework.dreamshops.mapper.EntityMapper;
import com.dailycodework.dreamshops.model.Cart;
import com.dailycodework.dreamshops.model.User;
import com.dailycodework.dreamshops.repository.CartRepository;
import com.dailycodework.dreamshops.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class CartService implements ICartService {
    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final EntityMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public CartDto getCart(Long id) {
        return mapper.toCartDto(loadCart(id));
    }

    @Override
    @Transactional
    public void clearCart(Long id) {
        Cart cart = loadCart(id);
        cart.clear();
        cartRepository.save(cart);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalPrice(Long id) {
        return loadCart(id).getTotalAmount();
    }

    @Override
    @Transactional
    public CartDto getCartByUserId(Long userId) {
        return mapper.toCartDto(findOrCreateCart(userId));
    }

    @Override
    @Transactional
    public Long getOrCreateCartId(Long userId) {
        return findOrCreateCart(userId).getId();
    }

    private Cart loadCart(Long id) {
        return cartRepository.findWithItemsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found"));
    }

    private Cart findOrCreateCart(Long userId) {
        return cartRepository.findWithItemsByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found!"));
            Cart cart = new Cart();
            cart.setUser(user);
            return cartRepository.save(cart);
        });
    }
}
