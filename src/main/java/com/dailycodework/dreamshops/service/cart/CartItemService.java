package com.dailycodework.dreamshops.service.cart;

import com.dailycodework.dreamshops.dto.CartDto;
import com.dailycodework.dreamshops.exceptions.InsufficientStockException;
import com.dailycodework.dreamshops.exceptions.ResourceNotFoundException;
import com.dailycodework.dreamshops.mapper.EntityMapper;
import com.dailycodework.dreamshops.model.Cart;
import com.dailycodework.dreamshops.model.CartItem;
import com.dailycodework.dreamshops.model.Product;
import com.dailycodework.dreamshops.repository.CartRepository;
import com.dailycodework.dreamshops.service.product.IProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CartItemService implements ICartItemService {
    private final CartRepository cartRepository;
    private final IProductService productService;
    private final EntityMapper mapper;

    @Override
    @Transactional
    public CartDto addItemToCart(Long cartId, Long productId, int quantity) {
        Cart cart = loadCart(cartId);
        Product product = productService.getProductById(productId);

        // If the product is already in the cart, increase its quantity; otherwise add a new line.
        CartItem item = findItem(cart, productId).orElseGet(() -> {
            CartItem newItem = new CartItem();
            newItem.setProduct(product);
            newItem.setQuantity(0);
            cart.addItem(newItem);
            return newItem;
        });
        applyQuantity(item, product, item.getQuantity() + quantity);
        cart.recalculateTotal();
        return mapper.toCartDto(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public CartDto removeItemFromCart(Long cartId, Long productId) {
        Cart cart = loadCart(cartId);
        CartItem item = findItem(cart, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));
        cart.removeItem(item);
        cart.recalculateTotal();
        return mapper.toCartDto(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public CartDto updateItemQuantity(Long cartId, Long productId, int quantity) {
        Cart cart = loadCart(cartId);
        CartItem item = findItem(cart, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));
        applyQuantity(item, item.getProduct(), quantity);
        cart.recalculateTotal();
        return mapper.toCartDto(cartRepository.save(cart));
    }

    private void applyQuantity(CartItem item, Product product, int quantity) {
        if (quantity > product.getInventory()) {
            throw new InsufficientStockException(product.getName());
        }
        item.setQuantity(quantity);
        item.setUnitPrice(product.getPrice()); // always price from the current catalog price
        item.recalculateTotal();
    }

    private Optional<CartItem> findItem(Cart cart, Long productId) {
        return cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(productId))
                .findFirst();
    }

    private Cart loadCart(Long cartId) {
        return cartRepository.findWithItemsById(cartId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found"));
    }
}
