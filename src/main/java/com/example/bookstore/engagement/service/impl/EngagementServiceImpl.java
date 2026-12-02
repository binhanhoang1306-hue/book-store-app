package com.example.bookstore.engagement.service.impl;

import com.example.bookstore.dto.book.BookDto;
import com.example.bookstore.engagement.dto.NotificationDto;
import com.example.bookstore.engagement.model.Favorite;
import com.example.bookstore.engagement.model.Notification;
import com.example.bookstore.engagement.repository.FavoriteRepository;
import com.example.bookstore.engagement.repository.NotificationRepository;
import com.example.bookstore.engagement.service.EngagementService;
import com.example.bookstore.exception.EntityNotFoundException;
import com.example.bookstore.mapper.BookMapper;
import com.example.bookstore.model.Book;
import com.example.bookstore.model.Order;
import com.example.bookstore.model.User;
import com.example.bookstore.repository.book.BookRepository;
import com.example.bookstore.repository.user.UserRepository;
import com.example.bookstore.service.impl.OrderServiceImpl.OrderCreatedEvent;
import com.example.bookstore.service.impl.OrderServiceImpl.OrderStatusChangedEvent;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class EngagementServiceImpl implements EngagementService {
    private final FavoriteRepository favoriteRepository;
    private final NotificationRepository notificationRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final BookMapper bookMapper;

    @Override
    public List<BookDto> getFavorites(Long userId) {
        return favoriteRepository.findByUserId(userId).stream()
                .map(Favorite::getBook)
                .map(bookMapper::toDto)
                .toList();
    }

    @Transactional
    @Override
    public void addFavorite(Long userId, Long bookId) {
        if (!favoriteRepository.existsByUserIdAndBookId(userId, bookId)) {
            User user = userRepository.findById(userId).orElseThrow(
                    () -> new EntityNotFoundException("Can't find user by id: " + userId)
            );
            Book book = bookRepository.findById(bookId).orElseThrow(
                    () -> new EntityNotFoundException("Can't find book by id: " + bookId)
            );
            favoriteRepository.save(new Favorite(user, book));
        }
    }

    @Transactional
    @Override
    public void removeFavorite(Long userId, Long bookId) {
        favoriteRepository.deleteByUserIdAndBookId(userId, bookId);
    }

    @Override
    public List<NotificationDto> getNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(n -> new NotificationDto(
                        n.getId(), n.getTitle(), n.getBody(), n.getKind(),
                        n.getOrderId(), n.isRead(), n.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    @Override
    public void markNotificationAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository
                .findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Không tìm thấy thông báo #" + notificationId
                ));
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @EventListener
    @Transactional
    public void handleOrderCreated(OrderCreatedEvent event) {
        Order order = event.order();
        Notification notification = new Notification(
                order.getUser(),
                "Đã tiếp nhận đơn hàng #" + order.getId(),
                "NookBook đang chuẩn bị đơn hàng " + order.getId() + " của bạn.",
                "ORDER",
                order.getId()
        );
        notificationRepository.save(notification);
    }

    @EventListener
    @Transactional
    public void handleOrderStatusChanged(OrderStatusChangedEvent event) {
        Order order = event.order();
        String title;
        String body;
        switch (order.getStatus()) {
            case SHIPPED:
                title = "Đơn hàng #" + order.getId() + " đang được giao";
                body = "Đơn hàng đã được bàn giao cho đơn vị vận chuyển.";
                break;
            case DELIVERED:
                title = "Đơn hàng #" + order.getId() + " đã giao thành công";
                body = "Chúc bạn đọc sách vui vẻ cùng NookBook!";
                break;
            case CANCELLED:
                title = "Đơn hàng #" + order.getId() + " đã bị hủy";
                body = "Đơn hàng #" + order.getId() + " đã được hủy thành công.";
                break;
            default:
                title = "Cập nhật đơn hàng #" + order.getId();
                body = "Trạng thái đơn hàng: " + order.getStatus();
                break;
        }
        Notification notification = new Notification(
                order.getUser(), title, body, "ORDER", order.getId()
        );
        notificationRepository.save(notification);
    }
}
