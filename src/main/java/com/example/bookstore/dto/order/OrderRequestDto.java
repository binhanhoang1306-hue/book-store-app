package com.example.bookstore.dto.order;

import com.example.bookstore.model.Order.PaymentMethod;
import jakarta.validation.constraints.NotBlank;

public record OrderRequestDto(
        @NotBlank String shippingAddress,
        String receiverName,
        String phone,
        PaymentMethod paymentMethod,
        String note
) {
    public OrderRequestDto(String shippingAddress) {
        this(shippingAddress, null, null, PaymentMethod.COD, null);
    }
}
