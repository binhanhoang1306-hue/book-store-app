package com.example.bookstore.service.impl;

import com.example.bookstore.dto.book.BookDto;
import com.example.bookstore.dto.book.BookDtoWithoutCategoryIds;
import com.example.bookstore.dto.book.BookRequestDto;
import com.example.bookstore.dto.book.BookSearchParametersDto;
import com.example.bookstore.dto.book.CategoryImportSummaryDto;
import com.example.bookstore.dto.common.PageDto;
import com.example.bookstore.exception.EntityNotFoundException;
import com.example.bookstore.mapper.BookMapper;
import com.example.bookstore.model.Book;
import com.example.bookstore.model.Category;
import com.example.bookstore.repository.book.BookRepository;
import com.example.bookstore.repository.book.BookSpecificationBuilder;
import com.example.bookstore.repository.category.CategoryRepository;
import com.example.bookstore.service.BookService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class BookServiceImpl implements BookService {
    private static final int GOOGLE_BOOKS_PAGE_SIZE = 40;
    private static final int MAX_IMPORT_PAGES = 25;

    private final BookRepository bookRepository;
    private final BookMapper bookMapper;
    private final BookSpecificationBuilder bookSpecificationBuilder;
    private final CategoryRepository categoryRepository;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    @Value("${google.books.api-key:}")
    private String googleBooksApiKey;

    public BookServiceImpl(
            BookRepository bookRepository,
            BookMapper bookMapper,
            BookSpecificationBuilder bookSpecificationBuilder,
            CategoryRepository categoryRepository,
            ObjectMapper objectMapper,
            RestClient.Builder restClientBuilder
    ) {
        this.bookRepository = bookRepository;
        this.bookMapper = bookMapper;
        this.bookSpecificationBuilder = bookSpecificationBuilder;
        this.categoryRepository = categoryRepository;
        this.objectMapper = objectMapper;
        this.restClient = restClientBuilder.build();
    }

    @Override
    public BookDto save(BookRequestDto requestDto) {
        Book book = bookMapper.toModel(requestDto);
        return bookMapper.toDto(bookRepository.save(book));
    }

    @Override
    public PageDto<BookDto> findAll(Pageable pageable) {
        Page<Book> bookPage = bookRepository.findAll(pageable);
        List<BookDto> dtos = bookPage.getContent().stream()
                .map(bookMapper::toDto)
                .toList();
        return new PageDto<>(
                dtos,
                bookPage.getNumber(),
                bookPage.getSize(),
                bookPage.getTotalElements(),
                bookPage.getTotalPages()
        );
    }

    @Override
    public PageDto<BookDtoWithoutCategoryIds> findAllByCategoryId(Long id, Pageable pageable) {
        Page<Book> bookPage = bookRepository.findAllByCategoryId(id, pageable);
        List<BookDtoWithoutCategoryIds> dtos = bookPage.getContent().stream()
                .map(bookMapper::toDtoWithoutCategories)
                .toList();
        return new PageDto<>(
                dtos,
                bookPage.getNumber(),
                bookPage.getSize(),
                bookPage.getTotalElements(),
                bookPage.getTotalPages()
        );
    }

    @Override
    public BookDto findById(Long id) {
        Book book = bookRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Can't find book by id: " + id)
        );
        return bookMapper.toDto(book);
    }

    @Override
    public PageDto<BookDto> search(
            BookSearchParametersDto searchParameters,
            Pageable pageable
    ) {
        Specification<Book> bookSpecification = bookSpecificationBuilder.build(searchParameters);
        Page<Book> bookPage = bookRepository.findAll(bookSpecification, pageable);
        List<BookDto> dtos = bookPage.getContent().stream()
                .map(bookMapper::toDto)
                .toList();
        return new PageDto<>(
                dtos,
                bookPage.getNumber(),
                bookPage.getSize(),
                bookPage.getTotalElements(),
                bookPage.getTotalPages()
        );
    }

    @Override
    public List<BookDto> getNewArrivals(int limit) {
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "id"));
        return bookRepository.findAll(pageable).getContent().stream()
                .map(bookMapper::toDto)
                .toList();
    }

    @Override
    public List<BookDto> getRecommended(int limit) {
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "price"));
        return bookRepository.findAll(pageable).getContent().stream()
                .map(bookMapper::toDto)
                .toList();
    }

    @Override
    public List<BookDto> searchExternal(String query, int limit) {
        return searchExternal(query, limit, 0, null);
    }

    private List<BookDto> searchExternal(
            String query,
            int limit,
            int startIndex,
            String language
    ) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        int safeLimit = Math.min(Math.max(limit, 1), GOOGLE_BOOKS_PAGE_SIZE);
        try {
            String body = restClient.get()
                    .uri(uriBuilder -> {
                        var builder = uriBuilder
                                .scheme("https")
                                .host("www.googleapis.com")
                                .path("/books/v1/volumes")
                                .queryParam("q", query.trim())
                                .queryParam("printType", "books")
                                .queryParam("maxResults", safeLimit)
                                .queryParam("startIndex", Math.max(startIndex, 0))
                                .queryParam("key", googleBooksApiKey);
                        if (language != null && !language.isBlank()) {
                            builder.queryParam("langRestrict", language);
                        }
                        return builder.build();
                    })
                    .retrieve()
                    .body(String.class);
            if (body == null) {
                return List.of();
            }

            JsonNode items = objectMapper.readTree(body).path("items");
            List<BookDto> result = new ArrayList<>();
            List<Category> allCategories = categoryRepository.findAll();
            for (JsonNode item : items) {
                JsonNode volume = item.path("volumeInfo");
                String title = truncate(volume.path("title").asText(""), 255);
                if (title.isBlank()) {
                    continue;
                }
                final String author = volume.path("authors").isArray()
                        && volume.path("authors").size() > 0
                        ? volume.path("authors").get(0).asText("")
                        : "Google Books";
                String isbn = firstIsbn(volume.path("industryIdentifiers"));
                if (isbn.isBlank()) {
                    String volumeId = item.path("id").asText("").trim();
                    if (volumeId.isBlank()) {
                        continue;
                    }
                    isbn = "GB-" + volumeId;
                }

                Optional<Book> existing = bookRepository.findByIsbn(isbn);
                if (existing.isPresent()) {
                    Book saved = existing.get();
                    String refreshedCover = getGoogleBooksCover(volume);
                    if (!refreshedCover.isBlank()) {
                        saved.setCoverImage(refreshedCover);
                    }
                    BigDecimal refreshedPrice = getGoogleBooksPrice(volume);
                    if (refreshedPrice.compareTo(BigDecimal.ZERO) > 0) {
                        saved.setPrice(refreshedPrice);
                    }
                    result.add(bookMapper.toDto(bookRepository.save(saved)));
                    continue;
                }

                String coverImage = getGoogleBooksCover(volume);
                String description = truncate(volume.path("description").asText(""), 255);
                BigDecimal price = getGoogleBooksPrice(volume);
                Set<Long> matchedCategoryIds = mapGoogleCategoryIds(
                        volume.path("categories"), allCategories);

                result.add(new BookDto()
                        .setId(0L)
                        .setTitle(title)
                        .setAuthor(truncate(author, 255))
                        .setIsbn(isbn)
                        .setPrice(price)
                        .setDescription(description)
                        .setCoverImage(coverImage)
                        .setStock(20)
                        .setCategoryIds(matchedCategoryIds));
            }
            return result;
        } catch (Exception e) {
            throw new IllegalArgumentException("Không thể tìm kiếm sách Google Books: "
                    + e.getMessage(), e);
        }
    }

    @Override
    public CategoryImportSummaryDto importExternalForCategory(
            Long categoryId,
            int targetCount
    ) {
        if (targetCount < 1 || targetCount > 200) {
            throw new IllegalArgumentException("Số sách mục tiêu phải từ 1 đến 200");
        }
        Category category = categoryRepository.findById(categoryId).orElseThrow(
                () -> new EntityNotFoundException("Không tìm thấy thể loại: " + categoryId)
        );

        long totalCount = bookRepository.countByCategoriesId(categoryId);
        int addedCount = 0;
        int pagesFetched = 0;
        Set<String> seenIsbns = new HashSet<>();
        String subjectQuery = googleBooksQueryForCategory(category);

        // Bước 1: Ưu tiên tìm theo danh sách tác giả Việt Nam
        for (String vietnameseAuthor : vietnameseAuthorsForCategory(categoryId)) {
            for (int startIndex = 0;
                    totalCount < targetCount && pagesFetched < MAX_IMPORT_PAGES;
                    startIndex += GOOGLE_BOOKS_PAGE_SIZE) {
                String query = subjectQuery + " inauthor:\"" + vietnameseAuthor + "\"";
                List<BookDto> candidates = searchExternal(
                        query, GOOGLE_BOOKS_PAGE_SIZE, startIndex, "vi");
                pagesFetched++;
                if (candidates.isEmpty()) {
                    break;
                }
                for (BookDto candidate : candidates) {
                    if (totalCount >= targetCount) {
                        break;
                    }
                    if (!isVietnameseAuthor(candidate.getAuthor(), vietnameseAuthor)) {
                        continue;
                    }
                    if (saveImportedCandidate(candidate, category, categoryId, seenIsbns)) {
                        totalCount++;
                        addedCount++;
                    }
                }
                if (candidates.size() < GOOGLE_BOOKS_PAGE_SIZE) {
                    break;
                }
            }
        }

        // Bước 2 (Fallback): Nếu vẫn chưa đủ targetCount, tìm rộng theo subjectQuery
        for (int startIndex = 0;
                totalCount < targetCount && pagesFetched < MAX_IMPORT_PAGES;
                startIndex += GOOGLE_BOOKS_PAGE_SIZE) {
            List<BookDto> candidates = searchExternal(
                    subjectQuery, GOOGLE_BOOKS_PAGE_SIZE, startIndex, "vi");
            pagesFetched++;
            if (candidates.isEmpty()) {
                break;
            }
            for (BookDto candidate : candidates) {
                if (totalCount >= targetCount) {
                    break;
                }
                if (saveImportedCandidate(candidate, category, categoryId, seenIsbns)) {
                    totalCount++;
                    addedCount++;
                }
            }
            if (candidates.size() < GOOGLE_BOOKS_PAGE_SIZE) {
                break;
            }
        }

        return new CategoryImportSummaryDto(
                categoryId,
                category.getName(),
                addedCount,
                totalCount
        );
    }

    private boolean saveImportedCandidate(
            BookDto candidate,
            Category category,
            Long categoryId,
            Set<String> seenIsbns
    ) {
        String isbn = candidate.getIsbn() == null
                ? ""
                : candidate.getIsbn().replace("-", "").trim();

        if (isbn.isBlank()) {
            String title = candidate.getTitle() == null
                    ? ""
                    : candidate.getTitle().trim().toLowerCase();
            String author = candidate.getAuthor() == null
                    ? ""
                    : candidate.getAuthor().trim().toLowerCase();
            if (title.isBlank()) {
                return false;
            }
            isbn = "GB-" + Integer.toHexString((title + "|" + author).hashCode());
        }

        if (!seenIsbns.add(isbn)) {
            return false;
        }

        Set<Category> targetCategories = new HashSet<>();
        targetCategories.add(category);
        if (candidate.getCategoryIds() != null && !candidate.getCategoryIds().isEmpty()) {
            targetCategories.addAll(categoryRepository.findAllById(candidate.getCategoryIds()));
        }

        Optional<Book> existing = bookRepository.findByIsbn(isbn);
        if (existing.isPresent()) {
            Book book = existing.get();
            boolean alreadyInCategory = book.getCategories().stream()
                    .anyMatch(existingCategory -> categoryId.equals(existingCategory.getId()));
            if (alreadyInCategory) {
                return false;
            }
            book.getCategories().addAll(targetCategories);
            bookRepository.save(book);
            return true;
        }

        Book book = new Book();
        book.setTitle(truncate(candidate.getTitle(), 255));
        book.setAuthor(truncate(candidate.getAuthor(), 255));
        book.setIsbn(isbn);
        book.setPrice(defaultPriceIfMissing(candidate.getPrice(), candidate.getTitle()));
        book.setDescription(truncate(candidate.getDescription(), 255));
        book.setCoverImage(candidate.getCoverImage());
        book.setStock(20);
        book.setCategories(targetCategories);
        bookRepository.save(book);
        return true;
    }

    private Set<Long> mapGoogleCategoryIds(JsonNode googleCategories, List<Category> categories) {
        Set<Long> ids = new HashSet<>();
        if (!googleCategories.isArray() || googleCategories.isEmpty()) {
            return ids;
        }
        StringBuilder rawBuilder = new StringBuilder();
        for (JsonNode node : googleCategories) {
            rawBuilder.append(' ').append(node.asText("").toLowerCase());
        }
        String raw = rawBuilder.toString();

        for (Category cat : categories) {
            String name = cat.getName() == null ? "" : cat.getName().toLowerCase();
            if (name.contains("văn học") && matchesAny(raw, "fiction", "literature", "novel")) {
                ids.add(cat.getId());
            } else if (name.contains("phát triển") && matchesAny(raw, "self-help", "success")) {
                ids.add(cat.getId());
            } else if (name.contains("kinh tế") && matchesAny(raw, "business", "economic")) {
                ids.add(cat.getId());
            } else if (name.contains("thiếu nhi") && matchesAny(raw, "juvenile", "children")) {
                ids.add(cat.getId());
            } else if (name.contains("lịch sử") && matchesAny(raw, "history", "philosophy")) {
                ids.add(cat.getId());
            } else if (name.contains("nghệ thuật") && matchesAny(raw, "art", "design", "music")) {
                ids.add(cat.getId());
            } else if (name.contains("khoa học")
                    && matchesAny(raw, "science", "computer", "technology")) {
                ids.add(cat.getId());
            } else if (name.contains("tâm lý") && matchesAny(raw, "psychology", "mental")) {
                ids.add(cat.getId());
            }
        }
        return ids;
    }

    private boolean matchesAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private BigDecimal defaultPriceIfMissing(BigDecimal price, String title) {
        if (price != null && price.compareTo(BigDecimal.ZERO) > 0) {
            return price;
        }
        String seed = title == null ? "nookbook" : title.trim().toLowerCase();
        int step = Math.floorMod(seed.hashCode(), 24);
        long vnd = 65_000L + step * 5_000L;
        return BigDecimal.valueOf(vnd);
    }

    private List<String> vietnameseAuthorsForCategory(Long categoryId) {
        return switch (categoryId.intValue()) {
            case 1 -> List.of(
                    "Nguyễn Nhật Ánh", "Nguyễn Ngọc Tư", "Nam Cao", "Tô Hoài",
                    "Bảo Ninh", "Nguyễn Huy Thiệp", "Vũ Trọng Phụng",
                    "Dương Thu Hương", "Nguyễn Phan Quế Mai"
            );
            case 2 -> List.of(
                    "Nguyễn Hiến Lê", "Nguyễn Duy Cần", "Thích Nhất Hạnh",
                    "Nguyễn Phi Vân", "Phạm Lữ Ân", "Đặng Hoàng Giang"
            );
            case 3 -> List.of(
                    "Nguyễn Phi Vân", "Lý Quí Trung", "Nguyễn Trần Bạt",
                    "Trần Đình Thiên", "Phạm Chi Lan", "Nguyễn Mạnh Hùng"
            );
            case 4 -> List.of(
                    "Nguyễn Nhật Ánh", "Tô Hoài", "Võ Quảng", "Đoàn Giỏi",
                    "Trần Đức Tiến", "Trần Hoài Dương", "Nguyễn Huy Tưởng"
            );
            case 5 -> List.of(
                    "Trần Trọng Kim", "Phan Bội Châu", "Dương Trung Quốc",
                    "Nguyễn Khắc Thuần", "Lê Văn Lan", "Nguyễn Hiến Lê"
            );
            case 6 -> List.of(
                    "Nguyễn Quân", "Bùi Xuân Phái", "Trịnh Công Sơn",
                    "Phan Cẩm Thượng", "Nguyễn Đình Đăng"
            );
            case 7 -> List.of(
                    "Nguyễn Lân Dũng", "Hoàng Tụy", "Nguyễn Văn Hiệu",
                    "Trần Nam Dũng", "Nguyễn Văn Tuệ", "Bùi Văn Ga"
            );
            case 8 -> List.of(
                    "Thích Nhất Hạnh", "Nguyễn Duy Cần", "Nguyễn Khắc Viện",
                    "Đặng Hoàng Giang", "Nguyễn Hiến Lê", "Lê Minh Quốc"
            );
            default -> List.of();
        };
    }

    private boolean isVietnameseAuthor(String actualAuthor, String expectedAuthor) {
        return normalizeAuthorName(actualAuthor).equals(normalizeAuthorName(expectedAuthor));
    }

    private String normalizeAuthorName(String author) {
        String normalized = Normalizer.normalize(
                        author == null ? "" : author,
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .replaceAll("[^a-zA-Z0-9]", " ")
                .toLowerCase(Locale.ROOT);
        String[] nameParts = normalized.trim().split("\\s+");
        Arrays.sort(nameParts);
        return String.join(" ", nameParts);
    }

    private String googleBooksQueryForCategory(Category category) {
        String categoryName = category.getName();
        String normalized = Normalizer.normalize(categoryName, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .replace("&", " ")
                .replaceAll("\\s+", " ")
                .trim()
                .toLowerCase(Locale.ROOT);
        String seededCategoryQuery = switch (category.getId().intValue()) {
            case 1 -> "subject:fiction";
            case 2 -> "subject:self-help";
            case 3 -> "subject:business";
            case 4 -> "subject:juvenile";
            case 5 -> "subject:history";
            case 6 -> "subject:art";
            case 7 -> "subject:science";
            case 8 -> "subject:psychology";
            default -> "";
        };
        if (!seededCategoryQuery.isBlank()) {
            return seededCategoryQuery;
        }
        if (normalized.startsWith("van hoc")) {
            return "subject:fiction";
        }
        if (normalized.startsWith("phat trien ban than")) {
            return "subject:self-help";
        }
        if (normalized.startsWith("kinh te")) {
            return "subject:business";
        }
        if (normalized.startsWith("thieu nhi")) {
            return "subject:juvenile";
        }
        if (normalized.startsWith("lich su")) {
            return "subject:history";
        }
        if (normalized.startsWith("nghe thuat")) {
            return "subject:art";
        }
        if (normalized.startsWith("khoa hoc")) {
            return "subject:science";
        }
        if (normalized.startsWith("tam ly")) {
            return "subject:psychology";
        }
        return categoryName;
    }

    @Override
    public BookDto importExternalOne(String isbn) {
        if (isbn == null || isbn.isBlank()) {
            throw new IllegalArgumentException("ISBN không được để trống");
        }
        String normalized = isbn.trim();
        Optional<Book> existing = bookRepository.findByIsbn(normalized);
        if (existing.isPresent()) {
            return bookMapper.toDto(existing.get());
        }

        try {
            String body = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("www.googleapis.com")
                            .path("/books/v1/volumes")
                            .queryParam("q", "isbn:" + normalized)
                            .queryParam("maxResults", 1)
                            .queryParam("key", googleBooksApiKey)
                            .build())
                    .retrieve()
                    .body(String.class);
            JsonNode item = body == null
                    ? objectMapper.createObjectNode()
                    : objectMapper.readTree(body).path("items").path(0);
            if (item.isMissingNode()) {
                throw new IllegalArgumentException("Không tìm thấy sách có ISBN: " + normalized);
            }

            JsonNode volume = item.path("volumeInfo");
            String title = truncate(volume.path("title").asText(""), 255);
            final String author = volume.path("authors").isArray()
                    && volume.path("authors").size() > 0
                    ? volume.path("authors").get(0).asText("")
                    : "Google Books";
            String coverImage = getGoogleBooksCover(volume);

            Category category = categoryRepository.findAll().stream()
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Chưa có thể loại để gán cho sách"));

            Book book = new Book();
            book.setTitle(title);
            book.setAuthor(truncate(author, 255));
            book.setIsbn(normalized);
            book.setPrice(getGoogleBooksPrice(volume));
            book.setDescription(truncate(volume.path("description").asText(""), 255));
            book.setCoverImage(coverImage);
            book.setStock(20);
            book.setCategories(Set.of(category));
            return bookMapper.toDto(bookRepository.save(book));
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Không thể import sách: " + e.getMessage(), e);
        }
    }

    @Override
    public List<BookDto> importExternal(String query, int limit, Long categoryId) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        Category category = categoryId == null
                ? categoryRepository.findAll().stream().findFirst().orElse(null)
                : categoryRepository.findById(categoryId).orElse(null);
        if (category == null) {
            throw new IllegalArgumentException("Không tìm thấy thể loại để import");
        }

        List<BookDto> imported = new ArrayList<>();
        for (BookDto external : searchExternal(query, safeLimit)) {
            if (external.getIsbn() == null || external.getIsbn().isBlank()) {
                continue;
            }
            Optional<Book> existing = bookRepository.findByIsbn(external.getIsbn());
            if (existing.isPresent()) {
                imported.add(bookMapper.toDto(existing.get()));
                continue;
            }

            Book book = new Book();
            book.setTitle(truncate(external.getTitle(), 255));
            book.setAuthor(truncate(external.getAuthor(), 255));
            book.setIsbn(external.getIsbn());
            book.setPrice(external.getPrice() == null
                    ? BigDecimal.ZERO
                    : external.getPrice());
            book.setDescription(truncate(external.getDescription(), 255));
            book.setCoverImage(external.getCoverImage());
            book.setStock(20);
            book.setCategories(Set.of(category));
            imported.add(bookMapper.toDto(bookRepository.save(book)));
        }
        return imported;
    }

    private String firstIsbn(JsonNode isbnNode) {
        if (!isbnNode.isArray()) {
            return "";
        }
        for (JsonNode isbn : isbnNode) {
            String value = isbn.has("identifier")
                    ? isbn.path("identifier").asText("")
                    : isbn.asText("");
            String type = isbn.path("type").asText("");
            String normalized = value.replace("-", "").trim();
            if (!normalized.isBlank()
                    && (type.isBlank() || type.contains("ISBN"))) {
                return truncate(normalized, 255);
            }
        }
        return "";
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private String getGoogleBooksCover(JsonNode volume) {
        JsonNode imageLinks = volume.path("imageLinks");
        String cover = imageLinks.path("thumbnail").asText("");
        if (cover.isBlank()) {
            cover = imageLinks.path("smallThumbnail").asText("");
        }
        if (cover.isBlank()) {
            return "";
        }
        if (cover.startsWith("http://")) {
            cover = "https://" + cover.substring("http://".length());
        }
        cover = cover
                .replace("&zoom=1", "&zoom=2")
                .replace("&zoom=5", "&zoom=2");
        String encoded = URLEncoder.encode(cover, StandardCharsets.UTF_8);
        return "/api/books/covers/proxy?url=" + encoded;
    }

    private BigDecimal getGoogleBooksPrice(JsonNode volume) {
        JsonNode saleInfo = volume.path("saleInfo");
        JsonNode priceNode = saleInfo.path("retailPrice");
        if (priceNode.isMissingNode()) {
            priceNode = saleInfo.path("listPrice");
        }
        if (priceNode.isMissingNode() || priceNode.path("amount").isMissingNode()) {
            return BigDecimal.ZERO;
        }
        try {
            String currency = priceNode.path("currencyCode").asText("");
            BigDecimal amount = new BigDecimal(priceNode.path("amount").asText("0"));
            if ("USD".equalsIgnoreCase(currency)) {
                amount = amount.multiply(new BigDecimal("25000"));
            }
            return amount.compareTo(BigDecimal.ZERO) > 0 ? amount : BigDecimal.ZERO;
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    @Override
    public BookDto updateBookById(Long id, BookRequestDto requestDto) {
        Book book = bookRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Can't find book by id: " + id)
        );
        bookMapper.updateModel(book, requestDto);
        return bookMapper.toDto(bookRepository.save(book));
    }

    @Override
    public void delete(Long id) {
        bookRepository.deleteById(id);
    }
}
