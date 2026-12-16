package com.example.bookstore.controller;

import com.example.bookstore.dto.book.BookDto;
import com.example.bookstore.dto.book.BookRequestDto;
import com.example.bookstore.dto.book.BookSearchParametersDto;
import com.example.bookstore.dto.book.CategoryImportSummaryDto;
import com.example.bookstore.dto.common.PageDto;
import com.example.bookstore.service.BookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import org.springframework.web.client.RestClient;

@Tag(name = "Book management", description = "Endpoints for managing books")
@RequiredArgsConstructor
@RestController
@Validated
@RequestMapping("/books")
public class BookController {
    private final BookService bookService;

    @GetMapping(value = "/covers/proxy")
    public ResponseEntity<byte[]> proxyCover(@RequestParam("url") String url) {
        if (!url.startsWith("https://books.google.com/")
                && !url.startsWith("https://books.googleusercontent.com/")
                && !url.startsWith("http://books.google.com/")) {
            return ResponseEntity.badRequest().build();
        }
        try {
            byte[] bytes = RestClient.create().get()
                    .uri(url)
                    .retrieve()
                    .body(byte[].class);
            if (bytes == null || bytes.length == 0) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .cacheControl(org.springframework.http.CacheControl.maxAge(
                            java.time.Duration.ofDays(7)))
                    .body(bytes);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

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
    public PageDto<BookDto> getAll(@ParameterObject @PageableDefault Pageable pageable) {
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

    @GetMapping("/external/search")
    public List<BookDto> searchExternal(
            @RequestParam("q") String query,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return bookService.searchExternal(query, limit);
    }

    @PostMapping("/external/import-one")
    public BookDto importExternalOne(@RequestParam("isbn") String isbn) {
        return bookService.importExternalOne(isbn);
    }

    @PostMapping("/external/import")
    @PreAuthorize("hasAuthority('ADMIN')")
    public List<BookDto> importExternal(
            @RequestParam("q") String query,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(required = false) Long categoryId
    ) {
        return bookService.importExternal(query, limit, categoryId);
    }

    @Operation(summary = "Import books until a category reaches its target count")
    @PostMapping("/external/import-category/{categoryId}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public CategoryImportSummaryDto importExternalForCategory(
            @PathVariable @Positive Long categoryId,
            @RequestParam(defaultValue = "200") @Min(1) @Max(200) int targetCount
    ) {
        return bookService.importExternalForCategory(categoryId, targetCount);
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
            @ParameterObject @PageableDefault Pageable pageable,
            BookSearchParametersDto searchParameters
    ) {
        return bookService.search(searchParameters, pageable);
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
