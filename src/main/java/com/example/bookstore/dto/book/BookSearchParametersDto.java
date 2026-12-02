package com.example.bookstore.dto.book;

import java.math.BigDecimal;

public record BookSearchParametersDto(
        String q,
        String[] titles,
        String[] authors,
        Long categoryId,
        BigDecimal minPrice,
        BigDecimal maxPrice
) {
}
