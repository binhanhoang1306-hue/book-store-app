package com.example.bookstore.dto.admin;

import java.math.BigDecimal;

public record TopBookDto(
        Long bookId,
        String title,
        String author,
        String coverImage,
        long totalSold,
        BigDecimal totalRevenue
) {
}
