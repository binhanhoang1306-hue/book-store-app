package com.example.bookstore.service.impl;

import com.example.bookstore.dto.book.BookDto;
import com.example.bookstore.service.ExternalBookSearchService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Service
public class ExternalBookSearchServiceImpl implements ExternalBookSearchService {
    private static final String OPEN_LIBRARY_API = "https://openlibrary.org/search.json";
    private static final String GOOGLE_BOOKS_API =
            "https://www.googleapis.com/books/v1/volumes";
    private static final int MAX_LIMIT = 20;
    private static final int DEFAULT_STOCK = 20;

    private final RestClient restClient = RestClient.create();

    @Override
    public List<BookDto> searchExternalBooks(String query, int limit, Long categoryId) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Search query must not be empty");
        }
        int safeLimit = Math.max(1, Math.min(limit, MAX_LIMIT));

        List<BookDto> openLibResults = fetchFromOpenLibrary(query, safeLimit, categoryId);
        if (!openLibResults.isEmpty()) {
            return openLibResults;
        }
        return fetchFromGoogleBooks(query, safeLimit, categoryId);
    }

    private List<BookDto> fetchFromOpenLibrary(String query, int limit, Long categoryId) {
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

            List<BookDto> results = new ArrayList<>();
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

                results.add(new BookDto()
                        .setTitle(title)
                        .setAuthor(author)
                        .setIsbn(isbn)
                        .setPrice(price)
                        .setDescription(desc)
                        .setCoverImage(coverImage)
                        .setStock(DEFAULT_STOCK)
                        .setCategoryIds(categoryId != null ? Set.of(categoryId) : Set.of()));
            }
            return results;
        } catch (Exception e) {
            log.warn("Open Library search failed: {}", e.getMessage());
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private List<BookDto> fetchFromGoogleBooks(String query, int limit, Long categoryId) {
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

            List<BookDto> results = new ArrayList<>();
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
                        "Sách tra cứu từ Google Books: " + title);
                String coverImage = extractCover(volumeInfo.get("imageLinks"));
                BigDecimal price = extractPrice(item.get("saleInfo"), title);

                results.add(new BookDto()
                        .setTitle(title)
                        .setAuthor(author)
                        .setIsbn(isbn)
                        .setPrice(price)
                        .setDescription(description)
                        .setCoverImage(coverImage)
                        .setStock(DEFAULT_STOCK)
                        .setCategoryIds(categoryId != null ? Set.of(categoryId) : Set.of()));
            }
            return results;
        } catch (Exception e) {
            log.warn("Google Books search failed: {}", e.getMessage());
            return List.of();
        }
    }

    private String stringVal(Object obj, String fallback) {
        if (obj == null) {
            return fallback;
        }
        String value = String.valueOf(obj).trim();
        return value.isEmpty() ? fallback : value;
    }

    private String extractAuthor(Object authorsObj) {
        if (authorsObj instanceof List<?> list && !list.isEmpty()) {
            return list.stream()
                    .limit(2)
                    .map(String::valueOf)
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("Nhiều tác giả");
        }
        return "Nhiều tác giả";
    }

    private String extractOpenLibIsbn(Object isbnObj, Object keyObj) {
        if (isbnObj instanceof List<?> list && !list.isEmpty()) {
            return String.valueOf(list.get(0));
        }
        if (keyObj != null) {
            String key = String.valueOf(keyObj).replaceAll("[^A-Za-z0-9]", "");
            if (key.length() >= 6) {
                return "OL-" + key.substring(Math.max(0, key.length() - 10));
            }
        }
        return "OL-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
    }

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
            Object thumb = m.get("thumbnail") != null
                    ? m.get("thumbnail")
                    : m.get("smallThumbnail");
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
