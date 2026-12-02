package com.example.bookstore.dto.category;

public record CategoryDto(
        Long id,
        String name,
        String description,
        Long bookCount
) {
    public CategoryDto(Long id, String name, String description) {
        this(id, name, description, 0L);
    }
}
