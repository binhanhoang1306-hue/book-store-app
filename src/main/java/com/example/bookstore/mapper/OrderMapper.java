package com.example.bookstore.mapper;

import com.example.bookstore.config.MapperConfig;
import com.example.bookstore.dto.order.OrderDto;
import com.example.bookstore.dto.order.OrderRequestDto;
import com.example.bookstore.dto.order.OrderUpdateRequestDto;
import com.example.bookstore.model.Order;
import com.example.bookstore.model.OrderItem;
import com.example.bookstore.model.ShoppingCart;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;

@Mapper(config = MapperConfig.class, uses = OrderItemMapper.class)
public interface OrderMapper {
    @Mapping(target = "status", source = "status", qualifiedByName = "stringToStatus")
    @Mapping(target = "paymentStatus", source = "paymentStatus",
            qualifiedByName = "stringToPaymentStatus")
    void update(@MappingTarget Order order, OrderUpdateRequestDto requestDto);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    @Mapping(target = "paymentMethod", source = "paymentMethod",
            qualifiedByName = "paymentMethodToString")
    @Mapping(target = "paymentStatus", source = "paymentStatus",
            qualifiedByName = "paymentStatusToString")
    OrderDto toDto(Order order);

    List<OrderDto> toDto(List<Order> orders);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "orderDate", expression = "java(getCurrentDate())")
    @Mapping(target = "status", expression = "java(getDefaultStatus())")
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "total", source = "shoppingCart",
            qualifiedByName = "totalPriceWithShipping")
    @Mapping(target = "shippingAddress", source = "requestDto.shippingAddress")
    @Mapping(target = "receiverName", source = "requestDto.receiverName")
    @Mapping(target = "phone", source = "requestDto.phone")
    @Mapping(target = "note", source = "requestDto.note")
    @Mapping(target = "paymentMethod", expression = "java(getPaymentMethod(requestDto))")
    @Mapping(target = "paymentStatus", expression = "java(getDefaultPaymentStatus())")
    @Mapping(target = "shippingFee", source = "shoppingCart",
            qualifiedByName = "calculateShippingFee")
    @Mapping(target = "orderItems",
            expression = "java(initOrderItems(shoppingCart, order))")
    Order initOrder(ShoppingCart shoppingCart, OrderRequestDto requestDto);

    default Set<OrderItem> initOrderItems(ShoppingCart shoppingCart, Order order) {
        return shoppingCart.getCartItems().stream()
                .map(cartItem -> {
                    OrderItem orderItem = new OrderItem();
                    orderItem.setOrder(order);
                    orderItem.setBook(cartItem.getBook());
                    orderItem.setQuantity(cartItem.getQuantity());
                    orderItem.setPrice(cartItem.getBook().getPrice());
                    orderItem.setBookTitle(cartItem.getBook().getTitle());
                    orderItem.setCoverImage(cartItem.getBook().getCoverImage());
                    return orderItem;
                })
                .collect(Collectors.toSet());
    }

    default LocalDateTime getCurrentDate() {
        return LocalDateTime.now();
    }

    default Order.Status getDefaultStatus() {
        return Order.Status.PROCESSING;
    }

    default Order.PaymentStatus getDefaultPaymentStatus() {
        return Order.PaymentStatus.UNPAID;
    }

    default Order.PaymentMethod getPaymentMethod(OrderRequestDto requestDto) {
        return requestDto.paymentMethod() != null
                ? requestDto.paymentMethod() : Order.PaymentMethod.COD;
    }

    @Named("totalPriceWithShipping")
    default BigDecimal getTotalPriceWithShipping(ShoppingCart shoppingCart) {
        BigDecimal subtotal = getSubtotal(shoppingCart);
        BigDecimal fee = calculateShippingFee(shoppingCart);
        return subtotal.add(fee);
    }

    @Named("calculateShippingFee")
    default BigDecimal calculateShippingFee(ShoppingCart shoppingCart) {
        BigDecimal subtotal = getSubtotal(shoppingCart);
        if (subtotal.compareTo(BigDecimal.ZERO) <= 0
                || subtotal.compareTo(BigDecimal.valueOf(300000)) >= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(25000);
    }

    default BigDecimal getSubtotal(ShoppingCart shoppingCart) {
        if (shoppingCart == null || shoppingCart.getCartItems() == null) {
            return BigDecimal.ZERO;
        }
        return shoppingCart.getCartItems().stream()
                .map(item -> item.getBook() != null && item.getBook().getPrice() != null
                        ? item.getBook().getPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
                        : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Named("statusToString")
    default String getStatusString(Order.Status status) {
        return status != null ? status.toString() : null;
    }

    @Named("stringToStatus")
    default Order.Status getStatus(String status) {
        return status != null ? Order.Status.valueOf(status.toUpperCase()) : null;
    }

    @Named("paymentMethodToString")
    default String getPaymentMethodString(Order.PaymentMethod method) {
        return method != null ? method.toString() : null;
    }

    @Named("paymentStatusToString")
    default String getPaymentStatusString(Order.PaymentStatus status) {
        return status != null ? status.toString() : null;
    }

    @Named("stringToPaymentStatus")
    default Order.PaymentStatus getPaymentStatus(String status) {
        return status != null ? Order.PaymentStatus.valueOf(status.toUpperCase()) : null;
    }
}
