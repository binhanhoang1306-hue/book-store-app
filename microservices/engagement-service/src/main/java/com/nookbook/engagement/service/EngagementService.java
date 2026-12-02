package com.nookbook.engagement.service;

import com.nookbook.engagement.dto.CreateNotificationRequestDto;
import com.nookbook.engagement.dto.NotificationDto;
import com.nookbook.engagement.model.Favorite;
import com.nookbook.engagement.model.Notification;
import com.nookbook.engagement.repository.FavoriteRepository;
import com.nookbook.engagement.repository.NotificationRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EngagementService {
    private final NotificationRepository notificationRepository;
    private final FavoriteRepository favoriteRepository;

    public List<NotificationDto> getNotifications(Long userId) {
        return notificationRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public void createNotification(CreateNotificationRequestDto req) {
        Notification n = new Notification();
        n.setUserId(req.userId());
        n.setTitle(req.title());
        n.setBody(req.body());
        n.setKind(req.kind() != null ? req.kind() : "ORDER");
        n.setOrderId(req.orderId());
        notificationRepository.save(n);
    }

    @Transactional
    public void markAsRead(Long userId, Long id) {
        notificationRepository.findById(id).ifPresent(n -> {
            if (n.getUserId().equals(userId)) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        });
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> list = notificationRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
        list.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(list);
    }

    public List<Long> getFavorites(Long userId) {
        return favoriteRepository.findAllByUserId(userId).stream()
                .map(Favorite::getBookId)
                .toList();
    }

    @Transactional
    public void addFavorite(Long userId, Long bookId) {
        if (!favoriteRepository.existsByUserIdAndBookId(userId, bookId)) {
            Favorite f = new Favorite();
            f.setUserId(userId);
            f.setBookId(bookId);
            favoriteRepository.save(f);
        }
    }

    @Transactional
    public void removeFavorite(Long userId, Long bookId) {
        favoriteRepository.deleteByUserIdAndBookId(userId, bookId);
    }

    private NotificationDto toDto(Notification n) {
        return new NotificationDto(
                n.getId(), n.getTitle(), n.getBody(),
                n.getKind(), n.getOrderId(), n.isRead(), n.getCreatedAt());
    }
}
