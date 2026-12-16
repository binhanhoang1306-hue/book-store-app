package com.example.bookstore.dto.book;

public record CategoryImportSummaryDto(
        Long categoryId,
        String categoryName,
        int addedCount,
        long totalCount
) {
}
