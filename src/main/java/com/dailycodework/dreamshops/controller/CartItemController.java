package com.dailycodework.dreamshops.controller;

import com.dailycodework.dreamshops.response.ApiResponse;
import com.dailycodework.dreamshops.security.AccessChecker;
import com.dailycodework.dreamshops.security.AuthenticatedUser;
import com.dailycodework.dreamshops.service.cart.ICartItemService;
import com.dailycodework.dreamshops.service.cart.ICartService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@RequestMapping("${api.prefix}/cartItems")
public class CartItemController {
    private final ICartItemService cartItemService;
    private final ICartService cartService;
    private final AccessChecker accessChecker;

    /** cartId is optional: without it the item goes into the logged-in user's own cart. */
    @PostMapping("/item/add")
    public ResponseEntity<ApiResponse> addItemToCart(@AuthenticationPrincipal AuthenticatedUser user,
                                                     @RequestParam(required = false) Long cartId,
                                                     @RequestParam Long productId,
                                                     @RequestParam @Min(1) @Max(1000) Integer quantity) {
        Long targetCartId = cartId;
        if (targetCartId == null) {
            targetCartId = cartService.getOrCreateCartId(user.id());
        } else if (!accessChecker.canAccessCart(targetCartId)) {
            throw new AccessDeniedException("Not your cart");
        }
        return ResponseEntity.ok(new ApiResponse("Add Item Success",
                cartItemService.addItemToCart(targetCartId, productId, quantity)));
    }

    @PreAuthorize("@access.canAccessCart(#cartId)")
    @DeleteMapping("/cart/{cartId}/item/{productId}/remove")
    public ResponseEntity<ApiResponse> removeItemFromCart(@PathVariable Long cartId, @PathVariable Long productId) {
        return ResponseEntity.ok(new ApiResponse("Remove Item Success",
                cartItemService.removeItemFromCart(cartId, productId)));
    }

    @PreAuthorize("@access.canAccessCart(#cartId)")
    @PutMapping("/cart/{cartId}/item/{productId}/update")
    public ResponseEntity<ApiResponse> updateItemQuantity(@PathVariable Long cartId,
                                                          @PathVariable Long productId,
                                                          @RequestParam @Min(1) @Max(1000) Integer quantity) {
        return ResponseEntity.ok(new ApiResponse("Update Item Success",
                cartItemService.updateItemQuantity(cartId, productId, quantity)));
    }
}
