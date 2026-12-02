package com.nookbook.catalog.service;

import com.nookbook.catalog.dto.BookDto;
import com.nookbook.catalog.dto.CategoryDto;
import com.nookbook.catalog.dto.CreateBookRequestDto;
import com.nookbook.catalog.dto.CreateCategoryRequestDto;
import com.nookbook.catalog.model.Book;
import com.nookbook.catalog.model.Category;
import com.nookbook.catalog.repository.BookRepository;
import com.nookbook.catalog.repository.CategoryRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CatalogService {
    private final BookRepository bookRepository;
    private final CategoryRepository categoryRepository;

    public Page<BookDto> getAllBooks(Pageable pageable) {
        return bookRepository.findAll(pageable).map(this::toBookDto);
    }

    public BookDto getBookById(Long id) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + id));
        return toBookDto(book);
    }

    public List<BookDto> getNewArrivals() {
        return bookRepository.findAll(PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "id")))
                .stream().map(this::toBookDto).toList();
    }

    public List<BookDto> getRecommendedBooks() {
        return bookRepository.findAll(PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "price")))
                .stream().map(this::toBookDto).toList();
    }

    public Page<BookDto> searchBooks(String q, Pageable pageable) {
        if (q == null || q.isBlank()) {
            return getAllBooks(pageable);
        }
        return bookRepository.searchByQuery(q.trim(), pageable).map(this::toBookDto);
    }

    @Transactional
    public BookDto createBook(CreateBookRequestDto req) {
        if (bookRepository.existsByIsbn(req.isbn())) {
            throw new IllegalStateException("ISBN already exists: " + req.isbn());
        }
        Book b = new Book();
        applyBookFields(b, req);
        return toBookDto(bookRepository.save(b));
    }

    @Transactional
    public BookDto updateBook(Long id, CreateBookRequestDto req) {
        Book b = bookRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + id));
        applyBookFields(b, req);
        return toBookDto(bookRepository.save(b));
    }

    @Transactional
    public void deleteBook(Long id) {
        bookRepository.deleteById(id);
    }

    @Transactional
    public void reserveStock(Long bookId, int quantity) {
        Book b = bookRepository.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + bookId));
        if (b.getStock() < quantity) {
            throw new IllegalStateException("Insufficient stock for book: " + b.getTitle());
        }
        b.setStock(b.getStock() - quantity);
        bookRepository.save(b);
    }

    @Transactional
    public void releaseStock(Long bookId, int quantity) {
        bookRepository.findById(bookId).ifPresent(b -> {
            b.setStock(b.getStock() + quantity);
            bookRepository.save(b);
        });
    }

    public List<CategoryDto> getAllCategories() {
        return categoryRepository.findAll().stream()
                .map(c -> new CategoryDto(
                        c.getId(), c.getName(), c.getDescription(),
                        bookRepository.countByCategoryId(c.getId())))
                .toList();
    }

    public CategoryDto getCategoryById(Long id) {
        Category c = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found: " + id));
        return new CategoryDto(
                c.getId(), c.getName(), c.getDescription(),
                bookRepository.countByCategoryId(c.getId()));
    }

    public List<BookDto> getBooksByCategory(Long categoryId) {
        return bookRepository.findAllByCategoryId(categoryId).stream()
                .map(this::toBookDto).toList();
    }

    @Transactional
    public CategoryDto createCategory(CreateCategoryRequestDto req) {
        if (categoryRepository.existsByName(req.name())) {
            throw new IllegalStateException("Category already exists: " + req.name());
        }
        Category c = new Category();
        c.setName(req.name());
        c.setDescription(req.description());
        c = categoryRepository.save(c);
        return new CategoryDto(c.getId(), c.getName(), c.getDescription(), 0);
    }

    @Transactional
    public CategoryDto updateCategory(Long id, CreateCategoryRequestDto req) {
        Category c = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found: " + id));
        c.setName(req.name());
        c.setDescription(req.description());
        c = categoryRepository.save(c);
        return new CategoryDto(
                c.getId(), c.getName(), c.getDescription(),
                bookRepository.countByCategoryId(c.getId()));
    }

    @Transactional
    public void deleteCategory(Long id) {
        if (bookRepository.countByCategoryId(id) > 0) {
            throw new IllegalStateException("Cannot delete category containing books");
        }
        categoryRepository.deleteById(id);
    }

    private void applyBookFields(Book b, CreateBookRequestDto req) {
        b.setTitle(req.title());
        b.setAuthor(req.author());
        b.setIsbn(req.isbn());
        b.setPrice(req.price());
        b.setDescription(req.description());
        b.setCoverImage(req.coverImage());
        if (req.stock() != null) {
            b.setStock(req.stock());
        }
        if (req.categoryIds() != null) {
            Set<Category> cats = new HashSet<>(categoryRepository.findAllById(req.categoryIds()));
            b.setCategories(cats);
        }
    }

    private BookDto toBookDto(Book b) {
        return new BookDto(
                b.getId(), b.getTitle(), b.getAuthor(), b.getIsbn(),
                b.getPrice(), b.getDescription(), b.getCoverImage(),
                b.getStock(),
                b.getCategories().stream().map(Category::getId).toList());
    }
}
