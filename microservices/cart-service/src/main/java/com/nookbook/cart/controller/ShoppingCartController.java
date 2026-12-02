package com.nookbook.cart.controller;

import com.nookbook.cart.dto.AddToCartRequestDto;
import com.nookbook.cart.dto.ShoppingCartDto;
import com.nookbook.cart.dto.UpdateCartItemRequestDto;
import com.nookbook.cart.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Shopping Cart", description = "Shopping cart operations")
@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class ShoppingCartController {
    private final CartService cartService;

    @Operation(summary = "Get current user's shopping cart")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @GetMapping
    public ShoppingCartDto getCart(@AuthenticationPrincipal Long userId) {
        return cartService.getCart(userId);
    }

    @Operation(summary = "Add book to shopping cart")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @PostMapping
    public ShoppingCartDto addToCart(
            @AuthenticationPrincipal Long userId,
            @RequestBody @Valid AddToCartRequestDto req) {
        return cartService.addToCart(userId, req);
    }

    @Operation(summary = "Update cart item quantity")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @PutMapping("/cart-items/{cartItemId}")
    public ShoppingCartDto updateCartItem(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long cartItemId,
            @RequestBody @Valid UpdateCartItemRequestDto req) {
        return cartService.updateCartItem(userId, cartItemId, req);
    }

    @Operation(summary = "Remove item from cart")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @DeleteMapping("/cart-items/{cartItemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeCartItem(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long cartItemId) {
        cartService.removeCartItem(userId, cartItemId);
    }

    @Operation(summary = "Clear entire cart")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearCart(@AuthenticationPrincipal Long userId) {
        cartService.clearCart(userId);
    }
}
