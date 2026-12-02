package com.nookbook.catalog.dto;

public record CategoryDto(
        Long id,
        String name,
        String description,
        long bookCount
) {}
