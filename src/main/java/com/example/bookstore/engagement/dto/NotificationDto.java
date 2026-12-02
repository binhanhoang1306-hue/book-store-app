package com.example.bookstore.engagement.dto;

import java.time.LocalDateTime;

public record NotificationDto(
        Long id,
        String title,
        String body,
        String kind,
        Long orderId,
        boolean isRead,
        LocalDateTime createdAt
) {
}
