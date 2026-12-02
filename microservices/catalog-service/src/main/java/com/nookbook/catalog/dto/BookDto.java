package com.nookbook.catalog.dto;

import java.math.BigDecimal;
import java.util.List;

public record BookDto(
        Long id,
        String title,
        String author,
        String isbn,
        BigDecimal price,
        String description,
        String coverImage,
        Integer stock,
        List<Long> categoryIds
) {}
