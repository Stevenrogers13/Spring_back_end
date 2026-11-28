package com.dailycodework.dreamshops.controller;

import com.dailycodework.dreamshops.response.ApiResponse;
import com.dailycodework.dreamshops.security.AuthenticatedUser;
import com.dailycodework.dreamshops.service.cart.ICartService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@RequestMapping("${api.prefix}/carts")
public class CartController {
    private final ICartService cartService;

    /** The logged-in user's own cart (created empty on first use). */
    @GetMapping("/my-cart")
    public ResponseEntity<ApiResponse> getMyCart(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new ApiResponse("Success", cartService.getCartByUserId(user.id())));
    }

    @PreAuthorize("@access.canAccessCart(#cartId)")
    @GetMapping("/{cartId}/my-cart")
    public ResponseEntity<ApiResponse> getCart(@PathVariable Long cartId) {
        return ResponseEntity.ok(new ApiResponse("Success", cartService.getCart(cartId)));
    }

    @PreAuthorize("@access.canAccessCart(#cartId)")
    @DeleteMapping("/{cartId}/clear")
    public ResponseEntity<ApiResponse> clearCart(@PathVariable Long cartId) {
        cartService.clearCart(cartId);
        return ResponseEntity.ok(new ApiResponse("Clear Cart Success!", null));
    }

    @PreAuthorize("@access.canAccessCart(#cartId)")
    @GetMapping("/{cartId}/cart/total-price")
    public ResponseEntity<ApiResponse> getTotalAmount(@PathVariable Long cartId) {
        return ResponseEntity.ok(new ApiResponse("Total Price", cartService.getTotalPrice(cartId)));
    }
}
