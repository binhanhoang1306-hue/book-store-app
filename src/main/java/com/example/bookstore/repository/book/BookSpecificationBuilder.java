package com.example.bookstore.repository.book;

import com.example.bookstore.dto.book.BookSearchParametersDto;
import com.example.bookstore.model.Book;
import com.example.bookstore.repository.SpecificationBuilder;
import com.example.bookstore.repository.SpecificationProviderManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class BookSpecificationBuilder implements SpecificationBuilder<Book> {
    private final SpecificationProviderManager<Book> bookSpecificationProviderManager;

    @Override
    public Specification<Book> build(BookSearchParametersDto searchParameters) {
        Specification<Book> spec = Specification.where(null);
        if (searchParameters.q() != null && !searchParameters.q().isBlank()) {
            String keyword = "%" + searchParameters.q().trim().toLowerCase() + "%";
            Specification<Book> querySpec = (root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("title")), keyword),
                    cb.like(cb.lower(root.get("author")), keyword),
                    cb.like(cb.lower(root.get("isbn")), keyword)
            );
            spec = spec.and(querySpec);
        }
        if (searchParameters.categoryId() != null) {
            Specification<Book> catSpec = (root, query, cb) -> cb.equal(
                    root.join("categories").get("id"), searchParameters.categoryId()
            );
            spec = spec.and(catSpec);
        }
        if (searchParameters.minPrice() != null) {
            Specification<Book> minPriceSpec = (root, query, cb) -> cb.greaterThanOrEqualTo(
                    root.get("price"), searchParameters.minPrice()
            );
            spec = spec.and(minPriceSpec);
        }
        if (searchParameters.maxPrice() != null) {
            Specification<Book> maxPriceSpec = (root, query, cb) -> cb.lessThanOrEqualTo(
                    root.get("price"), searchParameters.maxPrice()
            );
            spec = spec.and(maxPriceSpec);
        }
        spec = addSpecificationCriteria(searchParameters.titles(), "title", spec);
        spec = addSpecificationCriteria(searchParameters.authors(), "author", spec);
        return spec;
    }

    private Specification<Book> addSpecificationCriteria(String[] params,
                                                         String key,
                                                         Specification<Book> spec) {
        if (params != null && params.length > 0) {
            spec = spec.and(bookSpecificationProviderManager
                    .getSpecificationProvider(key).getSpecification(params));
        }
        return spec;
    }
}
