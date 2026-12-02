package com.nookbook.catalog.repository;

import com.nookbook.catalog.model.Book;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long> {
    @Query("SELECT DISTINCT b FROM Book b JOIN b.categories c WHERE c.id = :categoryId")
    List<Book> findAllByCategoryId(@Param("categoryId") Long categoryId);

    @Query("SELECT COUNT(DISTINCT b.id) FROM Book b JOIN b.categories c WHERE c.id = :categoryId")
    long countByCategoryId(@Param("categoryId") Long categoryId);

    @Query("SELECT b FROM Book b WHERE "
            + "LOWER(b.title) LIKE LOWER(CONCAT('%', :q, '%')) OR "
            + "LOWER(b.author) LIKE LOWER(CONCAT('%', :q, '%')) OR "
            + "LOWER(b.isbn) LIKE LOWER(CONCAT('%', :q, '%'))")
    Page<Book> searchByQuery(@Param("q") String q, Pageable pageable);

    boolean existsByIsbn(String isbn);
}
