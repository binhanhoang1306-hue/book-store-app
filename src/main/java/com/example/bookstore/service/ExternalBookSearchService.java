package com.example.bookstore.service;

import com.example.bookstore.dto.book.BookDto;
import java.util.List;

public interface ExternalBookSearchService {
    List<BookDto> searchExternalBooks(String query, int limit, Long categoryId);
}
