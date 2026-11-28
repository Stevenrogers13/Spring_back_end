package com.dailycodework.dreamshops.security;

import com.dailycodework.dreamshops.enums.Role;
import com.dailycodework.dreamshops.repository.CartRepository;
import com.dailycodework.dreamshops.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resource-level authorization ("is this YOUR cart/order?"), used from @PreAuthorize as @access.
 * Without these checks any logged-in user could read or change anyone else's data by guessing ids (IDOR).
 */
@Component("access")
@RequiredArgsConstructor
public class AccessChecker {
    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;

    public boolean isSelfOrAdmin(Long userId) {
        return SecurityUtils.currentUser()
                .map(user -> user.role() == Role.ADMIN || user.id().equals(userId))
                .orElse(false);
    }

    public boolean canAccessCart(Long cartId) {
        return SecurityUtils.currentUser()
                .map(user -> user.role() == Role.ADMIN || cartRepository.existsByIdAndUserId(cartId, user.id()))
                .orElse(false);
    }

    public boolean canAccessOrder(Long orderId) {
        return SecurityUtils.currentUser()
                .map(user -> user.role() == Role.ADMIN || orderRepository.existsByIdAndUserId(orderId, user.id()))
                .orElse(false);
    }
}
