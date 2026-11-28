package com.dailycodework.dreamshops.service.order;

import com.dailycodework.dreamshops.dto.OrderDto;
import com.dailycodework.dreamshops.exceptions.InsufficientStockException;
import com.dailycodework.dreamshops.exceptions.InvalidRequestException;
import com.dailycodework.dreamshops.mapper.EntityMapper;
import com.dailycodework.dreamshops.model.Cart;
import com.dailycodework.dreamshops.model.CartItem;
import com.dailycodework.dreamshops.model.Order;
import com.dailycodework.dreamshops.model.Product;
import com.dailycodework.dreamshops.model.User;
import com.dailycodework.dreamshops.repository.CartRepository;
import com.dailycodework.dreamshops.repository.OrderRepository;
import com.dailycodework.dreamshops.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private CartRepository cartRepository;

    private OrderService orderService;
    private User user;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, productRepository, cartRepository, new EntityMapper("/api/v1"));
        user = new User();
        user.setId(1L);
    }

    private Cart cartWith(Product product, int quantity) {
        Cart cart = new Cart();
        cart.setId(5L);
        cart.setUser(user);
        CartItem item = new CartItem();
        item.setProduct(product);
        item.setQuantity(quantity);
        item.setUnitPrice(product.getPrice());
        item.recalculateTotal();
        cart.addItem(item);
        cart.recalculateTotal();
        return cart;
    }

    private Product product(long id, String price) {
        Product product = new Product();
        product.setId(id);
        product.setName("Phone");
        product.setPrice(new BigDecimal(price));
        product.setInventory(10);
        return product;
    }

    @Test
    void emptyCartIsRejected() {
        Cart cart = new Cart();
        cart.setUser(user);
        when(cartRepository.findWithItemsByUserId(1L)).thenReturn(Optional.of(cart));

        assertThrows(InvalidRequestException.class, () -> orderService.placeOrder(1L));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void outOfStockFailsTheWholeOrder() {
        Product product = product(3L, "10.00");
        when(cartRepository.findWithItemsByUserId(1L)).thenReturn(Optional.of(cartWith(product, 2)));
        when(productRepository.decrementInventory(3L, 2)).thenReturn(0);

        assertThrows(InsufficientStockException.class, () -> orderService.placeOrder(1L));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void successfulOrderChargesCurrentPriceAndEmptiesTheCart() {
        Product product = product(3L, "19.99");
        Cart cart = cartWith(product, 3);
        when(cartRepository.findWithItemsByUserId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.decrementInventory(3L, 3)).thenReturn(1);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(99L);
            return order;
        });
        when(cartRepository.save(any(Cart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderDto order = orderService.placeOrder(1L);

        assertEquals(99L, order.id());
        assertEquals(new BigDecimal("59.97"), order.totalAmount());
        assertEquals("PENDING", order.status());
        assertEquals(1, order.items().size());
        assertTrue(cart.getItems().isEmpty());
        assertEquals(BigDecimal.ZERO, cart.getTotalAmount());
    }
}
