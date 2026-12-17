package com.example.bookstore.service;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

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
import com.example.bookstore.service.impl.BookServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {
    private static final Long ID = 1L;
    @Mock
    private BookRepository bookRepository;

    @Mock
    private BookMapper bookMapper;

    @Mock
    private BookSpecificationBuilder bookSpecificationBuilder;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private RestClient.Builder restClientBuilder;
    
    @InjectMocks
    private BookServiceImpl bookService;
    private BookRequestDto bookRequestDto;
    private BookRequestDto updateBookRequestDto;
    private Book book;
    private Book updatedBook;
    private BookDto bookResponseDto;
    private BookDto updatedBookResponseDto;
    private BookDtoWithoutCategoryIds bookDtoWithoutCategoryIds;
    private Category category;

    @Test
    @DisplayName("Verify save() method with valid requestDto")
    void save_ValidCreateProductRequestDto_ReturnValidBookDto() {
        when(bookMapper.toModel(bookRequestDto)).thenReturn(book);
        when(bookRepository.save(book)).thenReturn(book);
        when(bookMapper.toDto(book)).thenReturn(bookResponseDto);

        BookDto actual = bookService.save(bookRequestDto);

        assertEquals(actual, bookResponseDto);
        verify(bookMapper).toModel(bookRequestDto);
        verify(bookRepository).save(book);
        verify(bookMapper).toDto(book);
        verifyNoMoreInteractions(bookRepository, bookMapper);
    }

    @Test
    @DisplayName("Verify findAll() method should return valid list")
    void findAll_ReturnValidListOfBookDto() {
        Pageable pageable = PageRequest.of(0, 10);
        List<Book> books = List.of(book);
        Page<Book> bookPage = new PageImpl<>(books);

        when(bookRepository.findAll(pageable)).thenReturn(bookPage);
        when(bookMapper.toDto(book)).thenReturn(bookResponseDto);

        PageDto<BookDto> actualPage = bookService.findAll(pageable);
        assertEquals(actualPage.content().size(), 1);
        assertEquals(actualPage.content().get(0), bookResponseDto);

        verify(bookRepository, Mockito.times(1)).findAll(pageable);
        verify(bookMapper).toDto(book);
    }

    @Test
    @DisplayName("Verify findAllByCategoryId() method")
    void findAllByCategoryId_ReturnValidListOfBookDtoWithoutCategoryIds() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Book> bookPage = new PageImpl<>(List.of(book));

        when(bookRepository.findAllByCategoryId(ID, pageable)).thenReturn(bookPage);
        when(bookMapper.toDtoWithoutCategories(book)).thenReturn(bookDtoWithoutCategoryIds);

        PageDto<BookDtoWithoutCategoryIds> actual = bookService.findAllByCategoryId(ID, pageable);

        assertEquals(actual.content().size(), 1);
        assertEquals(actual.content().get(0), bookDtoWithoutCategoryIds);

        verify(bookRepository, Mockito.times(1)).findAllByCategoryId(ID, pageable);
        verify(bookMapper, Mockito.times(1)).toDtoWithoutCategories(book);
    }

    @Test
    @DisplayName("Verify findById() method should return valid list")
    void findById_ValidBookId_ReturnValidBookDto() {
        when(bookRepository.findById(ID)).thenReturn(Optional.of(book));
        when(bookMapper.toDto(book)).thenReturn(bookResponseDto);

        BookDto actual = bookService.findById(ID);

        assertEquals(actual, bookResponseDto);
        verify(bookRepository, Mockito.times(1)).findById(ID);
        verify(bookMapper, Mockito.times(1)).toDto(book);
        verifyNoMoreInteractions(bookRepository, bookMapper);
    }

    @Test
    @DisplayName("Verify findById() method with not valid id")
    void findById_InvalidBookId_ShouldThrowException() {
        Long id = 100L;
        when(bookRepository.findById(id)).thenReturn(Optional.empty());
        EntityNotFoundException ex = assertThrows(EntityNotFoundException.class,
                () -> bookService.findById(id));

        String expected = "Can't find book by id: " + id;
        assertEquals(expected, ex.getMessage());
    }

    @Test
    @DisplayName("Verify updateBookById() method with valid request")
    void updateBookById_ValidBookRequestDto_ReturnValidBookDto() {
        when(bookRepository.findById(ID)).thenReturn(Optional.of(book));
        when(bookRepository.save(book)).thenReturn(book);
        when(bookMapper.toDto(book)).thenReturn(bookResponseDto);

        BookDto updatedBookDto = bookService.updateBookById(ID, bookRequestDto);

        assertEquals(updatedBookDto, bookResponseDto);
    }

    @Test
    @DisplayName("Verify updateBookById() method with not valid id")
    void updateBookById_NotValidId_ShouldThrowException() {
        Long id = -100L;
        when(bookRepository.findById(id)).thenReturn(Optional.empty());
        EntityNotFoundException ex = assertThrows(EntityNotFoundException.class,
                () -> bookService.updateBookById(id, bookRequestDto));

        String expected = "Can't find book by id: " + id;
        assertEquals(expected, ex.getMessage());
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("Verify search() method with valid param")
    void search_ValidSearchParams_ReturnValidBookDtoList() {
        BookSearchParametersDto searchParameters = new BookSearchParametersDto(
                null, null, null, null, null, null);
        Specification<Book> specification = mock(Specification.class);
        Pageable pageable = PageRequest.of(0, 10);
        List<Book> books = List.of(book);
        Page<Book> bookPage = new PageImpl<>(books);

        when(bookSpecificationBuilder.build(searchParameters)).thenReturn(specification);
        when(bookRepository.findAll(specification, pageable)).thenReturn(bookPage);
        when(bookMapper.toDto(book)).thenReturn(bookResponseDto);

        PageDto<BookDto> pageResult = bookService.search(searchParameters, pageable);
        assertEquals(pageResult.content().size(), 1);
        assertEquals(pageResult.content().get(0), bookResponseDto);
    }

    @Test
    @DisplayName("Import pages until target and deduplicates repeated ISBNs")
    void importExternalForCategory_PaginatesAndDeduplicatesIsbns() {
        Category category = new Category();
        category.setId(ID);
        category.setName("Văn học");
        when(categoryRepository.findById(ID)).thenReturn(Optional.of(category));
        when(bookRepository.countByCategoriesId(ID)).thenReturn(0L);
        when(bookRepository.findByIsbn(anyString())).thenReturn(Optional.empty());

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(startsWith("https://www.googleapis.com/books/v1/volumes")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("startIndex", "0"))
                .andExpect(requestTo(containsString("inauthor:%22")))
                .andExpect(queryParam("langRestrict", "vi"))
                .andRespond(withSuccess(responseWithRepeatedIsbn(), MediaType.APPLICATION_JSON));
        server.expect(requestTo(startsWith("https://www.googleapis.com/books/v1/volumes")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("startIndex", "40"))
                .andExpect(requestTo(containsString("inauthor:%22")))
                .andExpect(queryParam("langRestrict", "vi"))
                .andRespond(withSuccess(
                        responseWithItems(List.of(externalItem("Next page", "9780000000002"))),
                        MediaType.APPLICATION_JSON
                ));

        BookServiceImpl service = new BookServiceImpl(
                bookRepository,
                bookMapper,
                bookSpecificationBuilder,
                categoryRepository,
                new ObjectMapper(),
                builder
        );
        ReflectionTestUtils.setField(service, "googleBooksApiKey", "test-key");

        CategoryImportSummaryDto result = service.importExternalForCategory(ID, 2);

        assertEquals(2, result.addedCount());
        assertEquals(2, result.totalCount());
        ArgumentCaptor<Book> savedBooks = ArgumentCaptor.forClass(Book.class);
        verify(bookRepository, times(2)).save(savedBooks.capture());
        assertTrue(savedBooks.getAllValues().stream()
                .allMatch(book -> book.getCategories().contains(category)));
        server.verify();
    }

    @Test
    @DisplayName("Attach an existing ISBN to the requested category")
    void importExternalForCategory_LinksExistingBookToCategory() {
        Category otherCategory = new Category();
        otherCategory.setId(2L);
        Category requestedCategory = new Category();
        requestedCategory.setId(ID);
        requestedCategory.setName("Văn học");
        Book existingBook = new Book();
        existingBook.setId(12L);
        existingBook.setTitle("Existing");
        existingBook.setAuthor("Nguyễn Nhật Ánh");
        existingBook.setIsbn("9780000000001");
        existingBook.setPrice(BigDecimal.TEN);
        existingBook.setCategories(new HashSet<>(Set.of(otherCategory)));
        BookDto existingBookDto = new BookDto()
                .setId(existingBook.getId())
                .setTitle(existingBook.getTitle())
                .setAuthor(existingBook.getAuthor())
                .setIsbn(existingBook.getIsbn())
                .setPrice(existingBook.getPrice());

        when(categoryRepository.findById(ID)).thenReturn(Optional.of(requestedCategory));
        when(bookRepository.countByCategoriesId(ID)).thenReturn(0L);
        when(bookRepository.findByIsbn(existingBook.getIsbn()))
                .thenReturn(Optional.of(existingBook));
        when(bookRepository.save(existingBook)).thenReturn(existingBook);
        when(bookMapper.toDto(existingBook)).thenReturn(existingBookDto);

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(startsWith("https://www.googleapis.com/books/v1/volumes")))
                .andExpect(queryParam("startIndex", "0"))
                .andExpect(requestTo(containsString("inauthor:%22")))
                .andExpect(queryParam("langRestrict", "vi"))
                .andRespond(withSuccess(
                        responseWithItems(List.of(
                                externalItem("Existing", existingBook.getIsbn()))),
                        MediaType.APPLICATION_JSON
                ));

        BookServiceImpl service = new BookServiceImpl(
                bookRepository,
                bookMapper,
                bookSpecificationBuilder,
                categoryRepository,
                new ObjectMapper(),
                builder
        );
        ReflectionTestUtils.setField(service, "googleBooksApiKey", "test-key");

        CategoryImportSummaryDto result = service.importExternalForCategory(ID, 1);

        assertEquals(1, result.addedCount());
        assertTrue(existingBook.getCategories().contains(requestedCategory));
        verify(bookRepository, times(2)).save(existingBook);
        server.verify();
    }

    @Test
    @DisplayName("Do not link an ISBN already in the category a second time")
    void importExternalForCategory_SkipsAlreadyLinkedExistingBook() {
        Category existingCategory = new Category();
        existingCategory.setId(ID);
        Category requestedCategory = new Category();
        requestedCategory.setId(ID);
        requestedCategory.setName("Văn học");
        Book existingBook = new Book();
        existingBook.setId(12L);
        existingBook.setTitle("Existing");
        existingBook.setAuthor("Nguyễn Nhật Ánh");
        existingBook.setIsbn("9780000000001");
        existingBook.setPrice(BigDecimal.TEN);
        existingBook.setCategories(new HashSet<>(Set.of(existingCategory)));
        BookDto existingBookDto = new BookDto()
                .setId(existingBook.getId())
                .setTitle(existingBook.getTitle())
                .setAuthor(existingBook.getAuthor())
                .setIsbn(existingBook.getIsbn())
                .setPrice(existingBook.getPrice());

        when(categoryRepository.findById(ID)).thenReturn(Optional.of(requestedCategory));
        when(bookRepository.countByCategoriesId(ID)).thenReturn(1L);
        when(bookRepository.findByIsbn(existingBook.getIsbn()))
                .thenReturn(Optional.of(existingBook));
        when(bookRepository.findByIsbn("9780000000002")).thenReturn(Optional.empty());
        when(bookRepository.save(existingBook)).thenReturn(existingBook);
        when(bookMapper.toDto(existingBook)).thenReturn(existingBookDto);

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(startsWith("https://www.googleapis.com/books/v1/volumes")))
                .andExpect(queryParam("startIndex", "0"))
                .andExpect(requestTo(containsString("inauthor:%22")))
                .andExpect(queryParam("langRestrict", "vi"))
                .andRespond(withSuccess(
                        responseWithItems(List.of(
                                externalItem("Existing", existingBook.getIsbn()),
                                externalItem("New book", "9780000000002"))),
                        MediaType.APPLICATION_JSON
                ));
        BookServiceImpl service = new BookServiceImpl(
                bookRepository,
                bookMapper,
                bookSpecificationBuilder,
                categoryRepository,
                new ObjectMapper(),
                builder
        );
        ReflectionTestUtils.setField(service, "googleBooksApiKey", "test-key");

        CategoryImportSummaryDto result = service.importExternalForCategory(ID, 2);

        assertEquals(1, result.addedCount());
        assertEquals(2, result.totalCount());
        assertTrue(existingBook.getCategories().contains(existingCategory));
        verify(bookRepository, times(1)).save(existingBook);
        server.verify();
    }

    @Test
    @DisplayName("Reject books whose first listed author is not Vietnamese whitelist")
    void importExternalForCategory_RejectsUnlistedAuthor() {
        Category category = new Category();
        category.setId(ID);
        category.setName("Văn học");
        when(categoryRepository.findById(ID)).thenReturn(Optional.of(category));
        when(bookRepository.countByCategoriesId(ID)).thenReturn(199L);
        when(bookRepository.findByIsbn("9780000000001")).thenReturn(Optional.empty());

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(startsWith("https://www.googleapis.com/books/v1/volumes")))
                .andExpect(requestTo(containsString("inauthor:%22")))
                .andRespond(withSuccess(
                        responseWithItems(List.of(
                                externalItem("Foreign book", "9780000000001",
                                        "J. K. Rowling", "vi"),
                                externalItem("English edition", "9780000000003",
                                        "Nguyễn Nhật Ánh", "en")
                        )),
                        MediaType.APPLICATION_JSON
                ));
        server.expect(requestTo(startsWith("https://www.googleapis.com/books/v1/volumes")))
                .andExpect(requestTo(containsString("inauthor:%22")))
                .andRespond(withSuccess(
                        responseWithItems(List.of(externalItem(
                                "Vietnamese book", "9780000000002",
                                "Nguyễn Ngọc Tư", "vi"))),
                        MediaType.APPLICATION_JSON
                ));

        BookServiceImpl service = new BookServiceImpl(
                bookRepository,
                bookMapper,
                bookSpecificationBuilder,
                categoryRepository,
                new ObjectMapper(),
                builder
        );
        ReflectionTestUtils.setField(service, "googleBooksApiKey", "test-key");

        CategoryImportSummaryDto result = service.importExternalForCategory(ID, 200);

        assertEquals(1, result.addedCount());
        assertEquals(200, result.totalCount());
        ArgumentCaptor<Book> savedBook = ArgumentCaptor.forClass(Book.class);
        verify(bookRepository).save(savedBook.capture());
        assertEquals("Nguyễn Ngọc Tư", savedBook.getValue().getAuthor());
        server.verify();
    }

    @BeforeEach
    void setUp() {
        category = new Category();
        category.setId(ID);
        category.setName("category");
        category.setDescription("category description");

        bookRequestDto = new BookRequestDto();
        bookRequestDto.setTitle("Title");
        bookRequestDto.setAuthor("Author");
        bookRequestDto.setIsbn("123-1234567890");
        bookRequestDto.setPrice(BigDecimal.valueOf(10L));
        bookRequestDto.setDescription("Description");
        bookRequestDto.setCoverImage("Cover Image");
        bookRequestDto.setCategoryIds(Set.of(ID));

        updateBookRequestDto = new BookRequestDto();
        updateBookRequestDto.setTitle("Updated title");
        updateBookRequestDto.setAuthor("Updated author");
        updateBookRequestDto.setIsbn("890-7654321321");
        updateBookRequestDto.setPrice(BigDecimal.valueOf(14.99));
        updateBookRequestDto.setDescription("Updated description");
        updateBookRequestDto.setCoverImage("Updated cover image");
        updateBookRequestDto.setCategoryIds(Set.of(ID));

        book = new Book();
        book.setId(ID);
        book.setTitle(bookRequestDto.getTitle());
        book.setAuthor(bookRequestDto.getAuthor());
        book.setIsbn(bookRequestDto.getIsbn());
        book.setPrice(bookRequestDto.getPrice());
        book.setDescription(bookRequestDto.getDescription());
        book.setCoverImage(bookRequestDto.getCoverImage());
        book.setCategories(Set.of(category));

        updatedBook = new Book();
        updatedBook.setId(book.getId());
        updatedBook.setTitle(updateBookRequestDto.getTitle());
        updatedBook.setAuthor(updateBookRequestDto.getAuthor());
        updatedBook.setIsbn(updateBookRequestDto.getIsbn());
        updatedBook.setPrice(updateBookRequestDto.getPrice());
        updatedBook.setDescription(updateBookRequestDto.getDescription());
        updatedBook.setCoverImage(updateBookRequestDto.getCoverImage());
        updatedBook.setCategories(Set.of(category));

        bookResponseDto = new BookDto();
        bookResponseDto.setId(book.getId());
        bookResponseDto.setTitle(book.getTitle());
        bookResponseDto.setAuthor(book.getAuthor());
        bookResponseDto.setIsbn(book.getIsbn());
        bookResponseDto.setPrice(book.getPrice());
        bookResponseDto.setDescription(book.getDescription());
        bookResponseDto.setCoverImage(book.getCoverImage());
        bookResponseDto.setCategoryIds(book.getCategories().stream()
                .map(Category::getId)
                .collect(Collectors.toSet()));

        updatedBookResponseDto = new BookDto();
        updatedBookResponseDto.setId(updatedBook.getId());
        updatedBookResponseDto.setTitle(updatedBook.getTitle());
        updatedBookResponseDto.setAuthor(updatedBook.getAuthor());
        updatedBookResponseDto.setIsbn(updatedBook.getIsbn());
        updatedBookResponseDto.setPrice(updatedBook.getPrice());
        updatedBookResponseDto.setDescription(updatedBook.getDescription());
        updatedBookResponseDto.setCoverImage(updatedBook.getCoverImage());
        updatedBookResponseDto.setCategoryIds(updatedBook.getCategories().stream()
                .map(Category::getId)
                .collect(Collectors.toSet()));

        bookDtoWithoutCategoryIds = new BookDtoWithoutCategoryIds();
        bookDtoWithoutCategoryIds.setId(book.getId());
        bookDtoWithoutCategoryIds.setTitle(book.getTitle());
        bookDtoWithoutCategoryIds.setAuthor(book.getAuthor());
        bookDtoWithoutCategoryIds.setIsbn(book.getIsbn());
        bookDtoWithoutCategoryIds.setPrice(book.getPrice());
        bookDtoWithoutCategoryIds.setDescription(book.getDescription());
        bookDtoWithoutCategoryIds.setCoverImage(book.getCoverImage());
    }

    private String responseWithRepeatedIsbn() {
        String items = IntStream.range(0, 40)
                .mapToObj(index -> externalItem("Book " + index, "9780000000001"))
                .collect(Collectors.joining(","));
        return "{\"items\":[" + items + "]}";
    }

    private String responseWithItems(List<String> items) {
        return "{\"items\":[" + String.join(",", items) + "]}";
    }

    private String externalItem(String title, String isbn) {
        return externalItem(title, isbn, "Nhat Anh Nguyen");
    }

    private String externalItem(String title, String isbn, String author) {
        return externalItem(title, isbn, author, "vi");
    }

    private String externalItem(String title, String isbn, String author, String language) {
        return "{\"volumeInfo\":{\"title\":\"" + title
                + "\",\"authors\":[\"" + author + "\"],"
                + "\"language\":\"" + language + "\","
                + "\"industryIdentifiers\":[{\"type\":\"ISBN_13\","
                + "\"identifier\":\"" + isbn + "\"}]}}";
    }
}
