package com.example.bookstore.controller;

import com.example.bookstore.dto.book.BookDto;
import com.example.bookstore.dto.book.BookRequestDto;
import com.example.bookstore.dto.book.BookSearchParametersDto;
import com.example.bookstore.dto.common.PageDto;
import com.example.bookstore.service.BookService;
import com.example.bookstore.service.ExternalBookSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Book management", description = "Endpoints for managing books")
@RequiredArgsConstructor
@RestController
@Validated
@RequestMapping("/books")
public class BookController {
    private final BookService bookService;
    private final ExternalBookSearchService externalBookSearchService;

    @Operation(summary = "Create book",
            description = "Add a new book in the book store database")
    @PreAuthorize("hasAuthority('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookDto createBook(@RequestBody @Valid BookRequestDto requestDto) {
        return bookService.save(requestDto);
    }

    @Operation(summary = "Get all", description = "Get list of existing books")
    @GetMapping
    public PageDto<BookDto> getAll(
            @ParameterObject @PageableDefault(size = 10) Pageable pageable) {
        return bookService.findAll(pageable);
    }

    @Operation(summary = "Get new arrivals", description = "Get latest books for home page")
    @GetMapping("/new-arrivals")
    public List<BookDto> getNewArrivals(
            @RequestParam(defaultValue = "10") int limit
    ) {
        return bookService.getNewArrivals(limit);
    }

    @Operation(summary = "Get recommended books", description = "Get recommended books for home")
    @GetMapping("/recommended")
    public List<BookDto> getRecommended(
            @RequestParam(defaultValue = "10") int limit
    ) {
        return bookService.getRecommended(limit);
    }

    @Operation(summary = "Get book by id",
            description = "Retrieve book by id from database")
    @GetMapping("/{id}")
    public BookDto getBookById(@PathVariable @Positive Long id) {
        return bookService.findById(id);
    }

    @Operation(summary = "Search books",
            description = "Search books by query or parameters")
    @GetMapping("/search")
    public PageDto<BookDto> searchBooks(
            @ParameterObject @PageableDefault(size = 10) Pageable pageable,
            BookSearchParametersDto searchParameters
    ) {
        return bookService.search(searchParameters, pageable);
    }

    @Operation(summary = "Search external books",
            description = "Search books from Open Library / Google Books API")
    @GetMapping("/external/search")
    public List<BookDto> searchExternalBooks(
            @RequestParam String q,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) Long categoryId
    ) {
        return externalBookSearchService.searchExternalBooks(q, limit, categoryId);
    }

    @Operation(summary = "Update book by id",
            description = "Update existing book by id")
    @PreAuthorize("hasAuthority('ADMIN')")
    @PutMapping("/{id}")
    public BookDto updateBookById(@PathVariable @Positive Long id,
                                  @RequestBody @Valid BookRequestDto requestDto) {
        return bookService.updateBookById(id, requestDto);
    }

    @Operation(summary = "Delete", description = "Delete book by id")
    @PreAuthorize("hasAuthority('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive Long id) {
        bookService.delete(id);
    }
}
