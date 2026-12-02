package com.example.bookstore.dto.order;

public record OrderUpdateRequestDto(
        String status,
        String paymentStatus
) {
    public OrderUpdateRequestDto(String status) {
        this(status, null);
    }
}
