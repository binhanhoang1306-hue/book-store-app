package com.example.bookstore.dto.cartitem;

import java.math.BigDecimal;

public record CartItemDto(
        Long id,
        Long bookId,
        String bookTitle,
        BigDecimal price,
        String coverImage,
        int quantity,
        BigDecimal lineTotal
) {
    public CartItemDto(Long id, Long bookId, String bookTitle, int quantity) {
        this(id, bookId, bookTitle, BigDecimal.ZERO, null, quantity, BigDecimal.ZERO);
    }
}
