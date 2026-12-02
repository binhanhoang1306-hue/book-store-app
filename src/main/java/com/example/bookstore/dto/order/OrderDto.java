package com.example.bookstore.dto.order;

import com.example.bookstore.dto.orderitem.OrderItemDto;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

public record OrderDto(
        Long id,
        Long userId,
        Set<OrderItemDto> orderItems,
        LocalDateTime orderDate,
        BigDecimal total,
        String status,
        String shippingAddress,
        String receiverName,
        String phone,
        String paymentMethod,
        String paymentStatus,
        BigDecimal shippingFee,
        String note
) {
    public OrderDto(
            Long id,
            Long userId,
            Set<OrderItemDto> orderItems,
            LocalDateTime orderDate,
            BigDecimal total,
            String status
    ) {
        this(id, userId, orderItems, orderDate, total, status,
                "", null, null, "COD", "UNPAID", BigDecimal.ZERO, null);
    }
}
