package com.example.bookstore.mapper;

import com.example.bookstore.config.MapperConfig;
import com.example.bookstore.dto.cartitem.CartItemDto;
import com.example.bookstore.dto.cartitem.CartItemRequestDto;
import com.example.bookstore.dto.cartitem.CartItemUpdateQuantityDto;
import com.example.bookstore.model.CartItem;
import java.math.BigDecimal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;

@Mapper(config = MapperConfig.class, uses = BookMapper.class)
public interface CartItemMapper {

    @Mapping(target = "bookId", source = "book.id")
    @Mapping(target = "bookTitle", source = "book.title")
    @Mapping(target = "price", source = "book.price")
    @Mapping(target = "coverImage", source = "book.coverImage")
    @Mapping(target = "lineTotal", source = "cartItem", qualifiedByName = "calculateLineTotal")
    CartItemDto toDto(CartItem cartItem);

    @Named("calculateLineTotal")
    default BigDecimal calculateLineTotal(CartItem cartItem) {
        if (cartItem == null || cartItem.getBook() == null
                || cartItem.getBook().getPrice() == null) {
            return BigDecimal.ZERO;
        }
        return cartItem.getBook().getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
    }

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "shoppingCart", ignore = true)
    @Mapping(target = "book", source = "bookId", qualifiedByName = "bookById")
    CartItem toModel(CartItemRequestDto cartItemRequestDtoDto);

    void update(@MappingTarget CartItem cartItem, CartItemUpdateQuantityDto cartItemDto);
}
