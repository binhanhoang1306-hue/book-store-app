package com.nookbook.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderDto(
        Long id,
        Long userId,
        List<OrderItemDto> orderItems,
        LocalDateTime orderDate,
        BigDecimal total,
        String status,
        String shippingAddress,
        String receiverName,
        String phone,
        String note,
        String paymentMethod,
        String paymentStatus,
        BigDecimal shippingFee
) {}
