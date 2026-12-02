package com.example.bookstore.dto.orderitem;

import java.math.BigDecimal;

public record OrderItemDto(
        Long id,
        Long bookId,
        String bookTitle,
        BigDecimal price,
        String coverImage,
        int quantity
) {
    public OrderItemDto(Long id, Long bookId, int quantity) {
        this(id, bookId, "", BigDecimal.ZERO, null, quantity);
    }
}
