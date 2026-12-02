package com.nookbook.engagement.controller;

import com.nookbook.engagement.service.EngagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Favorites", description = "User favorite books")
@RestController
@RequestMapping("/favorites")
@RequiredArgsConstructor
public class FavoriteController {
    private final EngagementService engagementService;

    @Operation(summary = "Get favorite book IDs")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @GetMapping
    public List<Long> getFavorites(@AuthenticationPrincipal Long userId) {
        return engagementService.getFavorites(userId);
    }

    @Operation(summary = "Add book to favorites")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @PostMapping("/{bookId}")
    @ResponseStatus(HttpStatus.CREATED)
    public void addFavorite(@AuthenticationPrincipal Long userId, @PathVariable Long bookId) {
        engagementService.addFavorite(userId, bookId);
    }

    @Operation(summary = "Remove book from favorites")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @DeleteMapping("/{bookId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFavorite(@AuthenticationPrincipal Long userId, @PathVariable Long bookId) {
        engagementService.removeFavorite(userId, bookId);
    }
}
