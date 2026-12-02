package com.example.bookstore.mapper;

import com.example.bookstore.config.MapperConfig;
import com.example.bookstore.dto.shoppingcart.ShoppingCartDto;
import com.example.bookstore.model.ShoppingCart;
import java.math.BigDecimal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(config = MapperConfig.class, uses = CartItemMapper.class)
public interface ShoppingCartMapper {
    @Mapping(target = "userId", source = "id")
    @Mapping(target = "totalPrice", source = "shoppingCart", qualifiedByName = "calculateTotal")
    ShoppingCartDto toDto(ShoppingCart shoppingCart);

    @Named("calculateTotal")
    default BigDecimal calculateTotal(ShoppingCart shoppingCart) {
        if (shoppingCart == null || shoppingCart.getCartItems() == null) {
            return BigDecimal.ZERO;
        }
        return shoppingCart.getCartItems().stream()
                .map(item -> item.getBook() != null && item.getBook().getPrice() != null
                        ? item.getBook().getPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
                        : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
