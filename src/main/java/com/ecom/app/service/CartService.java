package com.ecom.app.service;

import com.ecom.app.dto.CartItemRequest;
import com.ecom.app.model.CartItem;
import com.ecom.app.model.Product;
import com.ecom.app.model.User;
import com.ecom.app.repository.CartItemRepository;
import com.ecom.app.repository.ProductRepository;
import com.ecom.app.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class CartService {
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    // Add item to cart
    public boolean addToCart(String userId, CartItemRequest request) {
        Optional<Product> productOpt = productRepository.findById(request.getProductId());
        if (productOpt.isEmpty()) {
            return false; // Product not found
        }
        Product product = productOpt.get();

        if (product.getStockQuantity() < request.getQuantity()) {
            return false; // Insufficient stock
        }

        Optional<User> userOpt = userRepository.findById(Long.valueOf(userId));
        if (userOpt.isEmpty()) {
            return false; // User not found
        }
        User user = userOpt.get();

        // Check if the product is already in the cart
        CartItem existingCartItem = cartItemRepository.findByUserAndProduct(user, product);
        // Update quantity if exists, else create new cart item
        if (existingCartItem != null) {
            existingCartItem.setQuantity(existingCartItem.getQuantity() + request.getQuantity());
            existingCartItem.setTotalPrice(product.getPrice().multiply(BigDecimal.valueOf(existingCartItem.getQuantity())));
            cartItemRepository.save(existingCartItem);
        }
        // else create new cart item
        else {
            CartItem cartItem = new CartItem();
            cartItem.setUser(user);
            cartItem.setProduct(product);
            cartItem.setQuantity(request.getQuantity());
            cartItem.setTotalPrice(product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity())));
            cartItemRepository.save(cartItem);
        }
        return true;
    }

    // Remove item from cart
    public boolean deleteItemFromCart(String userId, Long productId) {
        Optional<User> userOpt = userRepository.findById(Long.valueOf(userId));
        if (userOpt.isEmpty()) {
            return false; // User not found
        }
        User user = userOpt.get();

        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isEmpty()) {
            return false; // Product not found
        }
        Product product = productOpt.get();

        CartItem cartItem = cartItemRepository.findByUserAndProduct(user, product);
        if (cartItem == null) {
            return false; // Cart item not found
        }

        cartItemRepository.delete(cartItem);
        return true;
    }

    // Get cart items for user
    public List<CartItem> getCart(String userId) {
        return userRepository.
                findById(Long.valueOf(userId))
                .map(cartItemRepository::findByUser)
                .orElse(List.of());
    }

    public void clearCart(String userId) {
        userRepository.
                findById(Long.valueOf(userId))
                .ifPresent(cartItemRepository::deleteByUser);
    }
}
