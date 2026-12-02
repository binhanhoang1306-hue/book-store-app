package com.example.bookstore.service.impl;

import com.example.bookstore.dto.category.CategoryDto;
import com.example.bookstore.dto.category.CategoryRequestDto;
import com.example.bookstore.dto.common.PageDto;
import com.example.bookstore.exception.EntityNotFoundException;
import com.example.bookstore.mapper.CategoryMapper;
import com.example.bookstore.model.Category;
import com.example.bookstore.repository.book.BookRepository;
import com.example.bookstore.repository.category.CategoryRepository;
import com.example.bookstore.service.CategoryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class CategoryServiceImpl implements CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final BookRepository bookRepository;

    @Override
    public PageDto<CategoryDto> findAll(Pageable pageable) {
        Page<Category> categoryPage = categoryRepository.findAll(pageable);
        List<CategoryDto> dtos = categoryPage.getContent().stream()
                .map(category -> {
                    long count = bookRepository.countByCategoriesId(category.getId());
                    return categoryMapper.toDto(category, count);
                })
                .toList();
        return new PageDto<>(
                dtos,
                categoryPage.getNumber(),
                categoryPage.getSize(),
                categoryPage.getTotalElements(),
                categoryPage.getTotalPages()
        );
    }

    @Override
    public CategoryDto getById(Long id) {
        Category category = categoryRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Can't find category by id: " + id)
        );
        long count = bookRepository.countByCategoriesId(id);
        return categoryMapper.toDto(category, count);
    }

    @Override
    public CategoryDto save(CategoryRequestDto requestDto) {
        Category category = categoryMapper.toModel(requestDto);
        return categoryMapper.toDto(categoryRepository.save(category), 0L);
    }

    @Override
    public CategoryDto update(Long id, CategoryRequestDto requestDto) {
        Category category = categoryRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException(
                        String.format("Can't update category. "
                                + "Category by id: %s doesn't exist", id)
                )
        );
        categoryMapper.update(category, requestDto);
        long count = bookRepository.countByCategoriesId(id);
        return categoryMapper.toDto(categoryRepository.save(category), count);
    }

    @Override
    public void deleteById(Long id) {
        Category category = categoryRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Can't find category by id: " + id)
        );
        long count = bookRepository.countByCategoriesId(id);
        if (count > 0) {
            throw new IllegalStateException(
                    "Không thể xóa thể loại vì vẫn còn " + count + " cuốn sách thuộc thể loại này."
            );
        }
        categoryRepository.deleteById(category.getId());
    }
}
