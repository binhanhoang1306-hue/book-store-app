package com.nookbook.order.dto;

import jakarta.validation.constraints.NotBlank;

public record PlaceOrderRequestDto(
        @NotBlank String shippingAddress,
        String receiverName,
        String phone,
        String note,
        String paymentMethod
) {}
