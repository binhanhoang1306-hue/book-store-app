package com.example.bookstore.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.bookstore.dto.category.CategoryDto;
import com.example.bookstore.dto.category.CategoryRequestDto;
import com.example.bookstore.dto.common.PageDto;
import com.example.bookstore.exception.EntityNotFoundException;
import com.example.bookstore.mapper.CategoryMapper;
import com.example.bookstore.model.Category;
import com.example.bookstore.repository.book.BookRepository;
import com.example.bookstore.repository.category.CategoryRepository;
import com.example.bookstore.service.impl.CategoryServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {
    private static final Long ID = 1L;
    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private CategoryServiceImpl categoryService;
    private Category category;
    private CategoryRequestDto categoryRequestDto;
    private CategoryDto categoryDto;

    @Test
    @DisplayName("Verify findAll() method was returned valid list")
    void findAll_ValidPageable_ShouldReturnAllCategories() {
        Pageable pageable = PageRequest.of(0, 10);
        List<Category> categories = List.of(category);
        Page<Category> categoryPage = new PageImpl<>(categories);

        when(categoryRepository.findAll(pageable)).thenReturn(categoryPage);
        when(bookRepository.countByCategoriesId(category.getId())).thenReturn(5L);
        when(categoryMapper.toDto(category, 5L)).thenReturn(categoryDto);

        PageDto<CategoryDto> pageResult = categoryService.findAll(pageable);

        assertEquals(1, pageResult.content().size());
        assertEquals(categoryDto, pageResult.content().get(0));

        verify(categoryRepository, Mockito.times(1)).findAll(pageable);
    }

    @Test
    @DisplayName("Verify getById() method with valid id was returned valid Dto")
    void getById_ValidId_ShouldReturnCategoryDto() {
        when(categoryRepository.findById(Mockito.anyLong()))
                .thenReturn(Optional.of(category));
        when(bookRepository.countByCategoriesId(ID)).thenReturn(5L);
        when(categoryMapper.toDto(category, 5L)).thenReturn(categoryDto);

        CategoryDto actual = categoryService.getById(ID);

        assertEquals(categoryDto, actual);
        verify(categoryRepository, Mockito.times(1)).findById(ID);
    }

    @Test
    @DisplayName("Verify getById() method with not valid id that an exception id thrown")
    void getById_NotValidId_ShouldThrowException() {
        Long id = -1L;

        when(categoryRepository.findById(id)).thenReturn(Optional.empty());
        EntityNotFoundException ex =
                assertThrows(EntityNotFoundException.class, () -> categoryService.getById(id));

        String expected = "Can't find category by id: " + id;
        String actual = ex.getMessage();

        assertEquals(expected, actual);
        verify(categoryRepository, Mockito.times(1)).findById(id);
    }

    @Test
    @DisplayName("Verify save() method was returned valid response")
    void save_ValidCategoryRequestDto_ShouldReturnCategoryDto() {
        Category cat = new Category();
        cat.setId(1L);
        cat.setName(categoryRequestDto.name());
        cat.setDescription(categoryRequestDto.description());

        CategoryDto expected =
                new CategoryDto(cat.getId(), cat.getName(), cat.getDescription());

        when(categoryMapper.toModel(categoryRequestDto)).thenReturn(cat);
        when(categoryRepository.save(cat)).thenReturn(cat);
        when(categoryMapper.toDto(cat, 0L)).thenReturn(expected);

        CategoryDto actual = categoryService.save(categoryRequestDto);

        assertEquals(expected, actual);
        verify(categoryRepository, Mockito.times(1)).save(cat);
    }

    @Test
    @DisplayName("Verify deleteById() throws exception when category has books")
    void deleteById_HasBooks_ShouldThrowIllegalStateException() {
        when(categoryRepository.findById(ID)).thenReturn(Optional.of(category));
        when(bookRepository.countByCategoriesId(ID)).thenReturn(3L);

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> categoryService.deleteById(ID)
        );
        assertEquals(
                "Không thể xóa thể loại vì vẫn còn 3 cuốn sách thuộc thể loại này.",
                ex.getMessage()
        );
    }

    @Test
    @DisplayName("Verify deleteById() succeeds when category has no books")
    void deleteById_NoBooks_ShouldDeleteSuccessfully() {
        when(categoryRepository.findById(ID)).thenReturn(Optional.of(category));
        when(bookRepository.countByCategoriesId(ID)).thenReturn(0L);

        categoryService.deleteById(ID);

        verify(categoryRepository, Mockito.times(1)).deleteById(ID);
    }

    @BeforeEach
    void setUp() {
        category = new Category();
        category.setId(1L);
        category.setName("test category");
        category.setDescription("test category description");

        categoryRequestDto = new CategoryRequestDto(
                "test category",
                "test category description");

        categoryDto = new CategoryDto(
                category.getId(),
                category.getName(),
                category.getDescription());
    }
}
