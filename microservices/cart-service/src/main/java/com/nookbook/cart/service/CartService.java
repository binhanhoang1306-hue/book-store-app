package com.nookbook.cart.service;

import com.nookbook.cart.dto.AddToCartRequestDto;
import com.nookbook.cart.dto.BookCatalogDto;
import com.nookbook.cart.dto.CartItemDto;
import com.nookbook.cart.dto.ShoppingCartDto;
import com.nookbook.cart.dto.UpdateCartItemRequestDto;
import com.nookbook.cart.model.CartItem;
import com.nookbook.cart.model.ShoppingCart;
import com.nookbook.cart.repository.ShoppingCartRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
public class CartService {
    private final ShoppingCartRepository cartRepository;
    private final RestClient restClient;

    @Value("${catalog.service.url}")
    private String catalogServiceUrl;

    @Transactional
    public ShoppingCartDto getCart(Long userId) {
        ShoppingCart cart = getOrCreateCart(userId);
        return toDto(cart);
    }

    @Transactional
    public ShoppingCartDto addToCart(Long userId, AddToCartRequestDto req) {
        BookCatalogDto book = fetchBookFromCatalog(req.bookId());
        if (book.stock() != null && book.stock() < req.quantity()) {
            throw new IllegalStateException("Insufficient stock for book: " + book.title());
        }

        ShoppingCart cart = getOrCreateCart(userId);
        Optional<CartItem> existing = cart.getCartItems().stream()
                .filter(ci -> ci.getBookId().equals(req.bookId()))
                .findFirst();

        if (existing.isPresent()) {
            CartItem item = existing.get();
            int nextQty = item.getQuantity() + req.quantity();
            if (book.stock() != null && book.stock() < nextQty) {
                throw new IllegalStateException("Insufficient stock for book: " + book.title());
            }
            item.setQuantity(nextQty);
            item.setPrice(book.price());
            item.setBookTitle(book.title());
            item.setCoverImage(book.coverImage());
        } else {
            CartItem item = new CartItem();
            item.setShoppingCart(cart);
            item.setBookId(book.id());
            item.setBookTitle(book.title());
            item.setPrice(book.price());
            item.setCoverImage(book.coverImage());
            item.setQuantity(req.quantity());
            cart.getCartItems().add(item);
        }
        return toDto(cartRepository.save(cart));
    }

    @Transactional
    public ShoppingCartDto updateCartItem(Long userId, Long itemId, UpdateCartItemRequestDto req) {
        ShoppingCart cart = getOrCreateCart(userId);
        CartItem item = cart.getCartItems().stream()
                .filter(ci -> ci.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));

        BookCatalogDto book = fetchBookFromCatalog(item.getBookId());
        if (book.stock() != null && book.stock() < req.quantity()) {
            throw new IllegalStateException("Insufficient stock for book: " + book.title());
        }
        item.setQuantity(req.quantity());
        return toDto(cartRepository.save(cart));
    }

    @Transactional
    public void removeCartItem(Long userId, Long itemId) {
        ShoppingCart cart = getOrCreateCart(userId);
        cart.getCartItems().removeIf(ci -> ci.getId().equals(itemId));
        cartRepository.save(cart);
    }

    @Transactional
    public void clearCart(Long userId) {
        ShoppingCart cart = getOrCreateCart(userId);
        cart.getCartItems().clear();
        cartRepository.save(cart);
    }

    private BookCatalogDto fetchBookFromCatalog(Long bookId) {
        return restClient.get()
                .uri(catalogServiceUrl + "/api/books/" + bookId)
                .retrieve()
                .body(BookCatalogDto.class);
    }

    private ShoppingCart getOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId)
                .orElseGet(() -> {
                    ShoppingCart c = new ShoppingCart();
                    c.setUserId(userId);
                    return cartRepository.save(c);
                });
    }

    private ShoppingCartDto toDto(ShoppingCart cart) {
        List<CartItemDto> items = cart.getCartItems().stream()
                .map(ci -> new CartItemDto(
                        ci.getId(),
                        ci.getBookId(),
                        ci.getBookTitle(),
                        ci.getPrice(),
                        ci.getCoverImage(),
                        ci.getQuantity(),
                        ci.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity()))))
                .toList();
        BigDecimal total = items.stream()
                .map(CartItemDto::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ShoppingCartDto(cart.getId(), cart.getUserId(), items, total);
    }
}
