package com.example.bookstore.engagement.service;

import com.example.bookstore.dto.book.BookDto;
import com.example.bookstore.engagement.dto.NotificationDto;
import java.util.List;

public interface EngagementService {
    List<BookDto> getFavorites(Long userId);

    void addFavorite(Long userId, Long bookId);

    void removeFavorite(Long userId, Long bookId);

    List<NotificationDto> getNotifications(Long userId);

    void markNotificationAsRead(Long userId, Long notificationId);
}
