package com.dailycodework.dreamshops.service.order;

import com.dailycodework.dreamshops.dto.OrderDto;
import com.dailycodework.dreamshops.enums.OrderStatus;
import com.dailycodework.dreamshops.exceptions.InsufficientStockException;
import com.dailycodework.dreamshops.exceptions.InvalidRequestException;
import com.dailycodework.dreamshops.exceptions.ResourceNotFoundException;
import com.dailycodework.dreamshops.mapper.EntityMapper;
import com.dailycodework.dreamshops.model.Cart;
import com.dailycodework.dreamshops.model.CartItem;
import com.dailycodework.dreamshops.model.Order;
import com.dailycodework.dreamshops.model.OrderItem;
import com.dailycodework.dreamshops.model.Product;
import com.dailycodework.dreamshops.repository.CartRepository;
import com.dailycodework.dreamshops.repository.OrderRepository;
import com.dailycodework.dreamshops.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService implements IOrderService {
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CartRepository cartRepository;
    private final EntityMapper mapper;

    /**
     * Everything below runs in ONE transaction: if any item is out of stock, the stock already
     * taken for earlier items is rolled back and no order is created.
     */
    @Override
    @Transactional
    public OrderDto placeOrder(Long userId) {
        Cart cart = cartRepository.findWithItemsByUserId(userId)
                .orElseThrow(() -> new InvalidRequestException("Your cart is empty"));
        if (cart.getItems().isEmpty()) {
            throw new InvalidRequestException("Your cart is empty");
        }

        Order order = new Order();
        order.setUser(cart.getUser());
        order.setOrderStatus(OrderStatus.PENDING);
        order.setOrderDate(Instant.now());

        // Fixed lock order (by product id) so two checkouts can never deadlock each other.
        List<CartItem> cartItems = cart.getItems().stream()
                .sorted(Comparator.comparing((CartItem item) -> item.getProduct().getId()))
                .toList();

        BigDecimal total = BigDecimal.ZERO;
        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            if (productRepository.decrementInventory(product.getId(), cartItem.getQuantity()) == 0) {
                throw new InsufficientStockException(product.getName());
            }
            // Charge the current catalog price, not whatever was cached in the cart.
            BigDecimal price = product.getPrice();
            order.addItem(new OrderItem(product, cartItem.getQuantity(), price));
            total = total.add(price.multiply(BigDecimal.valueOf(cartItem.getQuantity())));
        }
        order.setTotalAmount(total);

        Order saved = orderRepository.save(order);
        cart.clear();
        cartRepository.save(cart);
        return mapper.toOrderDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDto getOrder(Long orderId) {
        return orderRepository.findWithItemsById(orderId)
                .map(mapper::toOrderDto)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDto> getUserOrders(Long userId) {
        return orderRepository.findByUserIdOrderByOrderDateDesc(userId).stream()
                .map(mapper::toOrderDto)
                .toList();
    }
}
