package com.dailycodework.dreamshops.controller;

import com.dailycodework.dreamshops.dto.OrderDto;
import com.dailycodework.dreamshops.response.ApiResponse;
import com.dailycodework.dreamshops.security.AuthenticatedUser;
import com.dailycodework.dreamshops.service.order.IOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("${api.prefix}/orders")
public class OrderController {
    private final IOrderService orderService;

    /** Places an order for the logged-in user from their cart. The user id is never taken from the request. */
    @PostMapping("/order")
    public ResponseEntity<ApiResponse> createOrder(@AuthenticationPrincipal AuthenticatedUser user) {
        OrderDto order = orderService.placeOrder(user.id());
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse("Item Order Success!", order));
    }

    @PreAuthorize("@access.canAccessOrder(#orderId)")
    @GetMapping("/{orderId}/order")
    public ResponseEntity<ApiResponse> getOrderById(@PathVariable Long orderId) {
        return ResponseEntity.ok(new ApiResponse("Success", orderService.getOrder(orderId)));
    }

    // Distinct path from the by-order-id route (two identical patterns would fail at startup).
    @PreAuthorize("@access.isSelfOrAdmin(#userId)")
    @GetMapping("/user/{userId}/order")
    public ResponseEntity<ApiResponse> getUserOrders(@PathVariable Long userId) {
        List<OrderDto> orders = orderService.getUserOrders(userId);
        return ResponseEntity.ok(new ApiResponse("Success", orders));
    }
}
