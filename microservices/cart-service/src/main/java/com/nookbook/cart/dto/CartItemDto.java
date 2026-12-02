package com.nookbook.cart.dto;

import java.math.BigDecimal;

public record CartItemDto(
        Long id,
        Long bookId,
        String bookTitle,
        BigDecimal price,
        String coverImage,
        int quantity,
        BigDecimal lineTotal
) {}
