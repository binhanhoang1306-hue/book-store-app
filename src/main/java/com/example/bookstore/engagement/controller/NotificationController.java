package com.example.bookstore.engagement.controller;

import com.example.bookstore.engagement.dto.NotificationDto;
import com.example.bookstore.engagement.service.EngagementService;
import com.example.bookstore.model.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Notifications management", description = "Endpoints for user notifications")
@RequiredArgsConstructor
@RestController
@RequestMapping("/notifications")
public class NotificationController {
    private final EngagementService engagementService;

    @Operation(summary = "Get notifications", description = "Retrieve notifications for user")
    @PreAuthorize("hasAuthority('USER')")
    @GetMapping
    public List<NotificationDto> getNotifications(@AuthenticationPrincipal User user) {
        return engagementService.getNotifications(user.getId());
    }

    @Operation(summary = "Mark notification as read", description = "Mark notification as read")
    @PreAuthorize("hasAuthority('USER')")
    @PatchMapping("/{id}/read")
    public void markAsRead(@AuthenticationPrincipal User user, @PathVariable Long id) {
        engagementService.markNotificationAsRead(user.getId(), id);
    }
}
