package com.nookbook.catalog.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public record CreateBookRequestDto(
        @NotBlank String title,
        @NotBlank String author,
        @NotBlank String isbn,
        @NotNull @DecimalMin("0.01") BigDecimal price,
        String description,
        String coverImage,
        Integer stock,
        List<Long> categoryIds
) {}
