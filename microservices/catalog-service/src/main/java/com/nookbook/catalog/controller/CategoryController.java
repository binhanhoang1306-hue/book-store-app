package com.nookbook.catalog.controller;

import com.nookbook.catalog.dto.BookDto;
import com.nookbook.catalog.dto.CategoryDto;
import com.nookbook.catalog.dto.CreateCategoryRequestDto;
import com.nookbook.catalog.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Categories", description = "Book categories management")
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {
    private final CatalogService catalogService;

    @Operation(summary = "Get all categories")
    @GetMapping
    public List<CategoryDto> getAllCategories() {
        return catalogService.getAllCategories();
    }

    @Operation(summary = "Get category by ID")
    @GetMapping("/{id}")
    public CategoryDto getCategoryById(@PathVariable Long id) {
        return catalogService.getCategoryById(id);
    }

    @Operation(summary = "Get books by category ID")
    @GetMapping("/{id}/books")
    public List<BookDto> getBooksByCategory(@PathVariable Long id) {
        return catalogService.getBooksByCategory(id);
    }

    @Operation(summary = "Create category (Admin)")
    @PreAuthorize("hasAuthority('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryDto createCategory(@RequestBody @Valid CreateCategoryRequestDto req) {
        return catalogService.createCategory(req);
    }

    @Operation(summary = "Update category (Admin)")
    @PreAuthorize("hasAuthority('ADMIN')")
    @PutMapping("/{id}")
    public CategoryDto updateCategory(
            @PathVariable Long id,
            @RequestBody @Valid CreateCategoryRequestDto req) {
        return catalogService.updateCategory(id, req);
    }

    @Operation(summary = "Delete category (Admin)")
    @PreAuthorize("hasAuthority('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long id) {
        catalogService.deleteCategory(id);
    }
}
