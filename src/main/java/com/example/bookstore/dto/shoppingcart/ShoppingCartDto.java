package com.example.bookstore.dto.shoppingcart;

import com.example.bookstore.dto.cartitem.CartItemDto;
import java.math.BigDecimal;
import java.util.Set;

public record ShoppingCartDto(
        Long id,
        Long userId,
        Set<CartItemDto> cartItems,
        BigDecimal totalPrice
) {
    public ShoppingCartDto(Long userId, Set<CartItemDto> cartItems) {
        this(userId, userId, cartItems, BigDecimal.ZERO);
    }
}
