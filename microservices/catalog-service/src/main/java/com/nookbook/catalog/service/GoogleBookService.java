package com.nookbook.catalog.service;

import com.nookbook.catalog.dto.BookDto;
import com.nookbook.catalog.dto.CreateBookRequestDto;
import com.nookbook.catalog.repository.BookRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Service
@RequiredArgsConstructor
public class GoogleBookService {
    private static final String OPEN_LIBRARY_API = "https://openlibrary.org/search.json";
    private static final String GOOGLE_BOOKS_API = "https://www.googleapis.com/books/v1/volumes";

    private final RestClient restClient;
    private final BookRepository bookRepository;
    private final CatalogService catalogService;

    public List<CreateBookRequestDto> searchExternalBooks(String query, int limit, Long categoryId) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Search query must not be empty");
        }
        int safeLimit = Math.max(1, Math.min(limit, 20));

        // 1. Try Open Library API first (free, no API key required, no daily quota limit)
        List<CreateBookRequestDto> openLibResults = fetchFromOpenLibrary(query, safeLimit, categoryId);
        if (!openLibResults.isEmpty()) {
            return openLibResults;
        }

        // 2. Fallback to Google Books API
        return fetchFromGoogleBooks(query, safeLimit, categoryId);
    }

    @SuppressWarnings("unchecked")
    private List<CreateBookRequestDto> fetchFromOpenLibrary(String query, int limit, Long categoryId) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(OPEN_LIBRARY_API)
                    .queryParam("q", query.trim())
                    .queryParam("limit", limit)
                    .toUriString();

            Map<String, Object> response = restClient.get()
                    .uri(url)
                    .header("User-Agent", "NookBookApp/1.0")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (response == null || !(response.get("docs") instanceof List<?> docs)) {
                return List.of();
            }

            List<CreateBookRequestDto> results = new ArrayList<>();
            for (Object docObj : docs) {
                if (!(docObj instanceof Map<?, ?> doc)) {
                    continue;
                }
                String title = stringVal(doc.get("title"), "Untitled Book");
                String author = extractAuthor(doc.get("author_name"));
                String isbn = extractOpenLibIsbn(doc.get("isbn"), doc.get("key"));
                String coverImage = doc.get("cover_i") instanceof Number coverId
                        ? "https://covers.openlibrary.org/b/id/" + coverId.longValue() + "-M.jpg"
                        : null;
                BigDecimal price = fallbackPrice(title);

                String firstPublish = doc.get("first_publish_year") != null
                        ? " (Xuất bản năm " + doc.get("first_publish_year") + ")"
                        : "";
                String desc = "Tác phẩm \"" + title + "\" của " + author + firstPublish
                        + " — Dữ liệu tra cứu từ Open Library.";

                results.add(new CreateBookRequestDto(
                        title,
                        author,
                        isbn,
                        price,
                        desc,
                        coverImage,
                        20,
                        categoryId != null ? List.of(categoryId) : List.of()));
            }
            return results;
        } catch (Exception e) {
            log.warn("Open Library search failed: {}", e.getMessage());
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private List<CreateBookRequestDto> fetchFromGoogleBooks(String query, int limit, Long categoryId) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(GOOGLE_BOOKS_API)
                    .queryParam("q", query.trim())
                    .queryParam("maxResults", limit)
                    .toUriString();

            Map<String, Object> response = restClient.get()
                    .uri(url)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (response == null || !(response.get("items") instanceof List<?> rawItems)) {
                return List.of();
            }

            List<CreateBookRequestDto> results = new ArrayList<>();
            for (Object itemObj : rawItems) {
                if (!(itemObj instanceof Map<?, ?> item)) {
                    continue;
                }
                Map<String, Object> volumeInfo = item.get("volumeInfo") instanceof Map<?, ?> m
                        ? (Map<String, Object>) m
                        : Map.of();

                String title = stringVal(volumeInfo.get("title"), "Untitled Book");
                String author = extractAuthor(volumeInfo.get("authors"));
                String isbn = extractIsbn(volumeInfo.get("industryIdentifiers"));
                String description = stringVal(volumeInfo.get("description"),
                        "Sách nhập từ Google Books: " + title);
                String coverImage = extractCover(volumeInfo.get("imageLinks"));
                BigDecimal price = extractPrice(item.get("saleInfo"), title);

                results.add(new CreateBookRequestDto(
                        title,
                        author,
                        isbn,
                        price,
                        description,
                        coverImage,
                        20,
                        categoryId != null ? List.of(categoryId) : List.of()));
            }
            return results;
        } catch (Exception e) {
            log.warn("Google Books search failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<BookDto> importFromGoogleBooks(String query, int limit, Long categoryId) {
        List<CreateBookRequestDto> candidates = searchExternalBooks(query, limit, categoryId);
        List<BookDto> imported = new ArrayList<>();
        for (CreateBookRequestDto draft : candidates) {
            if (bookRepository.existsByIsbn(draft.isbn())) {
                log.debug("Skipping existing ISBN {}", draft.isbn());
                continue;
            }
            imported.add(catalogService.createBook(draft));
        }
        return imported;
    }

    private String stringVal(Object obj, String fallback) {
        if (obj == null) return fallback;
        String s = String.valueOf(obj).trim();
        return s.isEmpty() ? fallback : s;
    }

    private String extractAuthor(Object authorsObj) {
        if (authorsObj instanceof List<?> list && !list.isEmpty()) {
            return list.stream().limit(2).map(String::valueOf)
                    .reduce((a, b) -> a + ", " + b).orElse("Nhiều tác giả");
        }
        return "Nhiều tác giả";
    }

    private String extractOpenLibIsbn(Object isbnObj, Object keyObj) {
        if (isbnObj instanceof List<?> list && !list.isEmpty()) {
            return String.valueOf(list.get(0));
        }
        if (keyObj != null) {
            String k = String.valueOf(keyObj).replaceAll("[^A-Za-z0-9]", "");
            if (k.length() >= 6) {
                return "OL-" + k.substring(Math.max(0, k.length() - 10));
            }
        }
        return "OL-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
    }

    @SuppressWarnings("unchecked")
    private String extractIsbn(Object identifiersObj) {
        if (identifiersObj instanceof List<?> list) {
            for (Object entryObj : list) {
                if (entryObj instanceof Map<?, ?> m && "ISBN_13".equals(m.get("type"))) {
                    return String.valueOf(m.get("identifier"));
                }
            }
            for (Object entryObj : list) {
                if (entryObj instanceof Map<?, ?> m && m.get("identifier") != null) {
                    return String.valueOf(m.get("identifier"));
                }
            }
        }
        return "GB-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
    }

    private String extractCover(Object imageLinksObj) {
        if (imageLinksObj instanceof Map<?, ?> m) {
            Object thumb = m.get("thumbnail") != null ? m.get("thumbnail") : m.get("smallThumbnail");
            if (thumb != null) {
                return String.valueOf(thumb).replace("http://", "https://");
            }
        }
        return null;
    }

    private BigDecimal extractPrice(Object saleInfoObj, String title) {
        if (saleInfoObj instanceof Map<?, ?> saleInfo
                && saleInfo.get("listPrice") instanceof Map<?, ?> listPrice
                && listPrice.get("amount") instanceof Number amount) {
            long rounded = Math.max(45000L, Math.round(amount.doubleValue() / 1000.0) * 1000L);
            if ("VND".equals(listPrice.get("currencyCode"))) {
                return BigDecimal.valueOf(rounded);
            }
        }
        return fallbackPrice(title);
    }

    private BigDecimal fallbackPrice(String title) {
        long base = 85000L + (Math.abs(title.hashCode()) % 17) * 10000L;
        return BigDecimal.valueOf(base);
    }
}
