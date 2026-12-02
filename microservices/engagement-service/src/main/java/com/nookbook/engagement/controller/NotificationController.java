package com.nookbook.engagement.controller;

import com.nookbook.engagement.dto.CreateNotificationRequestDto;
import com.nookbook.engagement.dto.NotificationDto;
import com.nookbook.engagement.service.EngagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Notifications", description = "User notification center")
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final EngagementService engagementService;

    @Operation(summary = "Get current user's notifications")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @GetMapping
    public List<NotificationDto> getNotifications(@AuthenticationPrincipal Long userId) {
        return engagementService.getNotifications(userId);
    }

    @Operation(summary = "Mark notification as read")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @PatchMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAsRead(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        engagementService.markAsRead(userId, id);
    }

    @Operation(summary = "Mark all notifications as read")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @PatchMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllAsRead(@AuthenticationPrincipal Long userId) {
        engagementService.markAllAsRead(userId);
    }

    @Operation(summary = "Internal: Create notification from Order Service")
    @PostMapping("/internal")
    @ResponseStatus(HttpStatus.CREATED)
    public void createInternal(@RequestBody @Valid CreateNotificationRequestDto req) {
        engagementService.createNotification(req);
    }
}
