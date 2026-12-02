package com.example.bookstore.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.bookstore.dto.book.BookDto;
import com.example.bookstore.engagement.dto.NotificationDto;
import com.example.bookstore.engagement.model.Favorite;
import com.example.bookstore.engagement.model.Notification;
import com.example.bookstore.engagement.repository.FavoriteRepository;
import com.example.bookstore.engagement.repository.NotificationRepository;
import com.example.bookstore.engagement.service.impl.EngagementServiceImpl;
import com.example.bookstore.mapper.BookMapper;
import com.example.bookstore.model.Book;
import com.example.bookstore.model.User;
import com.example.bookstore.repository.book.BookRepository;
import com.example.bookstore.repository.user.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EngagementServiceTest {
    @Mock
    private FavoriteRepository favoriteRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private BookRepository bookRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BookMapper bookMapper;

    @InjectMocks
    private EngagementServiceImpl engagementService;

    private User user;
    private Book book;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);

        book = new Book();
        book.setId(10L);
        book.setTitle("Nhà giả kim");
        book.setPrice(BigDecimal.valueOf(129000));
    }

    @Test
    @DisplayName("Add favorite book: saves favorite entity")
    void addFavorite_ValidBook_SavesFavorite() {
        when(favoriteRepository.existsByUserIdAndBookId(1L, 10L)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));

        engagementService.addFavorite(1L, 10L);

        verify(favoriteRepository).save(any(Favorite.class));
    }

    @Test
    @DisplayName("Remove favorite book: deletes favorite entity")
    void removeFavorite_ExistingFavorite_DeletesEntity() {
        engagementService.removeFavorite(1L, 10L);

        verify(favoriteRepository).deleteByUserIdAndBookId(1L, 10L);
    }

    @Test
    @DisplayName("Get favorites: returns list of BookDto")
    void getFavorites_ReturnsList() {
        final Favorite favorite = new Favorite();
        favorite.setId(100L);
        favorite.setUser(user);
        favorite.setBook(book);

        when(favoriteRepository.findByUserId(1L)).thenReturn(List.of(favorite));
        final BookDto bookDto = new BookDto();
        bookDto.setId(10L);
        when(bookMapper.toDto(book)).thenReturn(bookDto);

        final List<BookDto> actual = engagementService.getFavorites(1L);

        assertEquals(1, actual.size());
        assertEquals(10L, actual.get(0).getId());
    }

    @Test
    @DisplayName("Mark notification read: sets isRead to true")
    void markNotificationRead_ExistingNotification_SetsReadTrue() {
        final Notification notification = new Notification();
        notification.setId(50L);
        notification.setUser(user);
        notification.setTitle("Đơn hàng mới");
        notification.setBody("Đơn của bạn đang chuẩn bị");
        notification.setKind("ORDER");
        notification.setCreatedAt(LocalDateTime.now());
        notification.setRead(false);

        when(notificationRepository.findByIdAndUserId(50L, 1L))
                .thenReturn(Optional.of(notification));
        when(notificationRepository.save(notification)).thenReturn(notification);

        engagementService.markNotificationAsRead(1L, 50L);

        assertEquals(true, notification.isRead());
        verify(notificationRepository).save(notification);
    }

    @Test
    @DisplayName("Get notifications: returns list of NotificationDto")
    void getNotifications_ReturnsList() {
        final Notification notification = new Notification();
        notification.setId(50L);
        notification.setUser(user);
        notification.setTitle("Đơn hàng mới");
        notification.setBody("Đơn của bạn đang chuẩn bị");
        notification.setKind("ORDER");
        notification.setCreatedAt(LocalDateTime.now());

        when(notificationRepository.findByUserIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(notification));

        final List<NotificationDto> list = engagementService.getNotifications(1L);

        assertEquals(1, list.size());
        assertEquals("Đơn hàng mới", list.get(0).title());
    }
}
