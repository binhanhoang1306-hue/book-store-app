package com.example.bookstore.service;

import com.example.bookstore.dto.book.BookDto;
import com.example.bookstore.dto.book.BookDtoWithoutCategoryIds;
import com.example.bookstore.dto.book.BookRequestDto;
import com.example.bookstore.dto.book.BookSearchParametersDto;
import com.example.bookstore.dto.book.CategoryImportSummaryDto;
import com.example.bookstore.dto.common.PageDto;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface BookService {
    BookDto save(BookRequestDto requestDto);

    PageDto<BookDto> findAll(Pageable pageable);

    PageDto<BookDtoWithoutCategoryIds> findAllByCategoryId(Long id, Pageable pageable);

    BookDto findById(Long id);

    PageDto<BookDto> search(BookSearchParametersDto searchParameters, Pageable pageable);

    List<BookDto> getNewArrivals(int limit);

    List<BookDto> getRecommended(int limit);

    List<BookDto> searchExternal(String query, int limit);

    BookDto importExternalOne(String isbn);

    List<BookDto> importExternal(String query, int limit, Long categoryId);

    CategoryImportSummaryDto importExternalForCategory(Long categoryId, int targetCount);

    BookDto updateBookById(Long id, BookRequestDto requestDto);

    void delete(Long id);
}
