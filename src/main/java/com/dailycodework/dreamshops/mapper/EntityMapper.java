package com.dailycodework.dreamshops.mapper;

import com.dailycodework.dreamshops.dto.CartDto;
import com.dailycodework.dreamshops.dto.CartItemDto;
import com.dailycodework.dreamshops.dto.CategoryDto;
import com.dailycodework.dreamshops.dto.ImageDto;
import com.dailycodework.dreamshops.dto.OrderDto;
import com.dailycodework.dreamshops.dto.OrderItemDto;
import com.dailycodework.dreamshops.dto.ProductDto;
import com.dailycodework.dreamshops.dto.UserDto;
import com.dailycodework.dreamshops.model.Cart;
import com.dailycodework.dreamshops.model.CartItem;
import com.dailycodework.dreamshops.model.Category;
import com.dailycodework.dreamshops.model.Order;
import com.dailycodework.dreamshops.model.OrderItem;
import com.dailycodework.dreamshops.model.Product;
import com.dailycodework.dreamshops.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * Explicit entity -> DTO mapping. Controllers never expose entities, so internal fields
 * (password hashes, lazy relations, bidirectional links) can never leak into API responses.
 * Call these inside a transaction: they read lazy associations.
 */
@Component
public class EntityMapper {
    private final String apiPrefix;

    public EntityMapper(@Value("${api.prefix}") String apiPrefix) {
        this.apiPrefix = apiPrefix;
    }

    public UserDto toUserDto(User user) {
        return new UserDto(user.getId(), user.getFirstName(), user.getLastName(), user.getEmail(), user.getRole());
    }

    public CategoryDto toCategoryDto(Category category) {
        return new CategoryDto(category.getId(), category.getName());
    }

    public ImageDto toImageDto(Long id, String fileName) {
        return new ImageDto(id, fileName, apiPrefix + "/images/image/download/" + id);
    }

    public ProductDto toProductDto(Product product, List<ImageDto> images) {
        return new ProductDto(
                product.getId(),
                product.getName(),
                product.getBrand(),
                product.getPrice(),
                product.getInventory(),
                product.getDescription(),
                toCategoryDto(product.getCategory()),
                images);
    }

    public CartDto toCartDto(Cart cart) {
        List<CartItemDto> items = cart.getItems().stream()
                .map(this::toCartItemDto)
                .sorted(Comparator.comparing(CartItemDto::productId))
                .toList();
        return new CartDto(cart.getId(), items, cart.getTotalAmount());
    }

    private CartItemDto toCartItemDto(CartItem item) {
        Product product = item.getProduct();
        return new CartItemDto(
                item.getId(),
                product.getId(),
                product.getName(),
                product.getBrand(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getTotalPrice());
    }

    public OrderDto toOrderDto(Order order) {
        List<OrderItemDto> items = order.getOrderItems().stream()
                .map(this::toOrderItemDto)
                .sorted(Comparator.comparing(OrderItemDto::productId))
                .toList();
        return new OrderDto(
                order.getId(),
                order.getUser().getId(),
                order.getOrderDate(),
                order.getTotalAmount(),
                order.getOrderStatus().name(),
                items);
    }

    private OrderItemDto toOrderItemDto(OrderItem item) {
        return new OrderItemDto(item.getProduct().getId(), item.getProductName(), item.getQuantity(), item.getPrice());
    }
}
