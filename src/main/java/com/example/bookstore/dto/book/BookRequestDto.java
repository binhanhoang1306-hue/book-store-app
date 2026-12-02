package com.example.bookstore.dto.book;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Set;
import lombok.Data;

@Data
public class BookRequestDto {
    @NotBlank(message = "should not be blank")
    private String title;
    @NotBlank(message = "should not be blank")
    private String author;
    @NotBlank(message = "should not be blank")
    @Size(min = 10, message = "should contain at least 10 characters")
    private String isbn;
    @NotNull(message = "should not be null")
    @Positive(message = "should be greater than 0")
    private BigDecimal price;
    private String description;
    private String coverImage;
    @Min(value = 0, message = "should be greater than or equal to 0")
    private int stock = 0;
    @NotEmpty(message = "should not be empty")
    private Set<Long> categoryIds;
}
