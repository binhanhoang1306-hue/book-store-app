package com.nookbook.catalog.controller;

import com.nookbook.catalog.dto.BookDto;
import com.nookbook.catalog.dto.CreateBookRequestDto;
import com.nookbook.catalog.service.CatalogService;
import com.nookbook.catalog.service.GoogleBookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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

@Tag(name = "Books", description = "Book catalog and stock management")
@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookController {
    private final CatalogService catalogService;
    private final GoogleBookService googleBookService;

    @Operation(summary = "Get all books (paginated)")
    @GetMapping
    public Page<BookDto> getAllBooks(Pageable pageable) {
        return catalogService.getAllBooks(pageable);
    }

    @Operation(summary = "Get book by ID")
    @GetMapping("/{id}")
    public BookDto getBookById(@PathVariable Long id) {
        return catalogService.getBookById(id);
    }

    @Operation(summary = "Get new arrivals")
    @GetMapping("/home/new")
    public List<BookDto> getNewArrivals() {
        return catalogService.getNewArrivals();
    }

    @Operation(summary = "Get recommended books")
    @GetMapping("/home/recommended")
    public List<BookDto> getRecommendedBooks() {
        return catalogService.getRecommendedBooks();
    }

    @Operation(summary = "Search books by title, author, or ISBN")
    @GetMapping("/search")
    public Page<BookDto> searchBooks(
            @RequestParam(required = false) String q,
            Pageable pageable) {
        return catalogService.searchBooks(q, pageable);
    }

    @Operation(summary = "Create book (Admin)")
    @PreAuthorize("hasAuthority('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookDto createBook(@RequestBody @Valid CreateBookRequestDto req) {
        return catalogService.createBook(req);
    }

    @Operation(summary = "Update book (Admin)")
    @PreAuthorize("hasAuthority('ADMIN')")
    @PutMapping("/{id}")
    public BookDto updateBook(
            @PathVariable Long id,
            @RequestBody @Valid CreateBookRequestDto req) {
        return catalogService.updateBook(id, req);
    }

    @Operation(summary = "Delete book (Admin)")
    @PreAuthorize("hasAuthority('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBook(@PathVariable Long id) {
        catalogService.deleteBook(id);
    }

    @Operation(summary = "Internal: Reserve book stock for order")
    @PostMapping("/{id}/stock/reserve")
    public void reserveStock(@PathVariable Long id, @RequestParam int quantity) {
        catalogService.reserveStock(id, quantity);
    }

    @Operation(summary = "Internal: Release book stock when order cancelled")
    @PostMapping("/{id}/stock/release")
    public void releaseStock(@PathVariable Long id, @RequestParam int quantity) {
        catalogService.releaseStock(id, quantity);
    }

    @Operation(summary = "Search live books from Google Books API")
    @GetMapping("/external/search")
    public List<CreateBookRequestDto> searchExternal(
            @RequestParam String q,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) Long categoryId) {
        return googleBookService.searchExternalBooks(q, limit, categoryId);
    }

    @Operation(summary = "Import books from Google Books API into catalog (Admin)")
    @PreAuthorize("hasAuthority('ADMIN')")
    @PostMapping("/external/import")
    @ResponseStatus(HttpStatus.CREATED)
    public List<BookDto> importFromGoogleBooks(
            @RequestParam String q,
            @RequestParam(defaultValue = "5") int limit,
            @RequestParam(required = false) Long categoryId) {
        return googleBookService.importFromGoogleBooks(q, limit, categoryId);
    }
}
