package com.nookbook.cart.dto;

import java.math.BigDecimal;

public record BookCatalogDto(
        Long id,
        String title,
        BigDecimal price,
        String coverImage,
        Integer stock
) {}
