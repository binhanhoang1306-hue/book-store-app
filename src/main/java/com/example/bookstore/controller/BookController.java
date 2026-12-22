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
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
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
import org.springframework.web.client.RestClientException;

@Tag(name = "Book management", description = "Endpoints for managing books")
@RequiredArgsConstructor
@RestController
@Validated
@RequestMapping("/books")
public class BookController {
    private static final Set<String> COVER_IMAGE_HOSTS = Set.of(
            "books.google.com",
            "books.googleusercontent.com",
            "covers.openlibrary.org"
    );
    private static final Color[] COVER_PALETTE = {
            new Color(0x7B3F31),
            new Color(0x315B52),
            new Color(0x36557A),
            new Color(0x795A32),
            new Color(0x62466D),
            new Color(0x3E666B)
    };
    private static final int MAX_CACHED_COVERS = 150;
    private static final int MAX_CACHED_COVER_BYTES = 512 * 1024;
    private static final RestClient COVER_CLIENT = createCoverClient();
    private static final Map<String, CachedCover> COVER_CACHE = Collections.synchronizedMap(
            new LinkedHashMap<>(MAX_CACHED_COVERS, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, CachedCover> eldest) {
                    return size() > MAX_CACHED_COVERS;
                }
            }
    );

    private final BookService bookService;

    private record CachedCover(byte[] bytes, MediaType contentType) {
    }

    private static RestClient createCoverClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(4));
        factory.setReadTimeout(Duration.ofSeconds(6));
        return RestClient.builder().requestFactory(factory).build();
    }

    @GetMapping(value = "/covers/proxy")
    public ResponseEntity<byte[]> proxyCover(@RequestParam("url") String url) {
        final URI source;
        try {
            source = URI.create(url);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
        if (!"https".equalsIgnoreCase(source.getScheme())
                || source.getHost() == null
                || !COVER_IMAGE_HOSTS.contains(source.getHost().toLowerCase())) {
            return ResponseEntity.badRequest().build();
        }

        CachedCover cached = COVER_CACHE.get(url);
        if (cached != null) {
            return ResponseEntity.ok()
                    .contentType(cached.contentType())
                    .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
                    .body(cached.bytes());
        }

        URI current = source;
        try {
            for (int redirects = 0; redirects <= 5; redirects++) {
                ResponseEntity<byte[]> upstream = COVER_CLIENT.get()
                        .uri(current)
                        .retrieve()
                        .toEntity(byte[].class);
                if (upstream.getStatusCode().is3xxRedirection()) {
                    URI location = upstream.getHeaders().getLocation();
                    if (location == null || redirects == 5) {
                        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
                    }
                    current = current.resolve(location);
                    if (!"https".equalsIgnoreCase(current.getScheme())
                            || current.getHost() == null
                            || !isAllowedCoverRedirectHost(current.getHost())) {
                        return ResponseEntity.badRequest().build();
                    }
                    continue;
                }

                byte[] bytes = upstream.getBody();
                if (bytes == null || !isImage(bytes)) {
                    return ResponseEntity.notFound().build();
                }
                MediaType contentType = upstream.getHeaders().getContentType();
                if (contentType == null || !"image".equals(contentType.getType())) {
                    contentType = imageType(bytes);
                }
                if (bytes.length <= MAX_CACHED_COVER_BYTES) {
                    COVER_CACHE.put(url, new CachedCover(bytes, contentType));
                }
                return ResponseEntity.ok()
                        .contentType(contentType)
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
                        .body(bytes);
            }
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
        } catch (RestClientException e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
        }
    }

    private boolean isAllowedCoverRedirectHost(String host) {
        String normalizedHost = host.toLowerCase();
        return COVER_IMAGE_HOSTS.contains(normalizedHost)
                || "archive.org".equals(normalizedHost)
                || normalizedHost.matches("ia\\d+\\.us\\.archive\\.org");
    }

    @GetMapping(value = "/covers/generated/{id}", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> generatedCover(@PathVariable @Positive Long id) {
        BookDto book = bookService.findById(id);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"book-cover-" + id + ".png\"")
                .body(generateCover(book));
    }

    private boolean isImage(byte[] bytes) {
        return bytes.length >= 12
                && ((bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF
                || bytes[0] == (byte) 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                || bytes[0] == 'G'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                || bytes[0] == 'R'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                && bytes[8] == 'W'
                && bytes[9] == 'E'
                && bytes[10] == 'B'
                && bytes[11] == 'P');
    }

    private MediaType imageType(byte[] bytes) {
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8) {
            return MediaType.IMAGE_JPEG;
        }
        if (bytes[0] == (byte) 0x89) {
            return MediaType.IMAGE_PNG;
        }
        if (bytes[0] == 'G') {
            return MediaType.IMAGE_GIF;
        }
        return MediaType.parseMediaType("image/webp");
    }

    private byte[] generateCover(BookDto book) {
        BufferedImage image = new BufferedImage(600, 900, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        Color accent = COVER_PALETTE[Math.floorMod(book.getId().intValue(),
                COVER_PALETTE.length)];
        try {
            graphics.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
            graphics.setColor(accent);
            graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
            graphics.setColor(new Color(255, 255, 255, 24));
            graphics.fillOval(320, -100, 360, 360);
            graphics.fillOval(-180, 640, 420, 420);
            graphics.setColor(new Color(0xF8F1E7));
            graphics.fillRoundRect(42, 48, 516, 804, 24, 24);
            graphics.setColor(accent);
            graphics.fillRect(42, 48, 516, 18);

            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
            graphics.drawString("BIA MINH HOA", 78, 118);
            graphics.setStroke(new BasicStroke(3));
            graphics.drawLine(78, 148, 522, 148);

            int fontSize = 42;
            List<String> titleLines;
            do {
                graphics.setFont(new Font(Font.SERIF, Font.BOLD, fontSize));
                titleLines = wrapText(graphics.getFontMetrics(), book.getTitle(), 444);
                if (titleLines.size() <= 7 || fontSize <= 28) {
                    break;
                }
                fontSize -= 2;
            } while (true);

            graphics.setColor(new Color(0x2F2925));
            int lineY = 250;
            int lineHeight = fontSize + 14;
            for (String line : titleLines) {
                graphics.drawString(line, 78, lineY);
                lineY += lineHeight;
            }

            graphics.setColor(accent);
            graphics.fillRoundRect(78, 690, 96, 8, 8, 8);
            graphics.setColor(new Color(0x50453E));
            graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 24));
            for (String line : wrapText(graphics.getFontMetrics(), book.getAuthor(), 444)) {
                graphics.drawString(line, 78, lineY);
                lineY += 34;
            }

            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
            graphics.setColor(accent);
            graphics.drawString("NOOKBOOK", 78, 810);
        } finally {
            graphics.dispose();
        }

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Could not generate book cover image", e);
        }
    }

    private List<String> wrapText(FontMetrics metrics, String text, int maxWidth) {
        List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && metrics.stringWidth(candidate) > maxWidth) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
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
            @ParameterObject @PageableDefault(size = 10) Pageable pageable,
            BookSearchParametersDto searchParameters
    ) {
        return bookService.search(searchParameters, pageable);
    }

    @Operation(summary = "Autocomplete books", description = "Quick search for suggestions")
    @GetMapping("/autocomplete")
    public List<BookDto> autocomplete(@RequestParam String q) {
        if (q == null || q.trim().length() < 2) {
            return List.of();
        }
        return bookService.search(new BookSearchParametersDto(
                q, null, null, null, null, null),
                PageRequest.of(0, 10)).content();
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
