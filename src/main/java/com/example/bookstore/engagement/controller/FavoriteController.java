package com.example.bookstore.engagement.controller;

import com.example.bookstore.dto.book.BookDto;
import com.example.bookstore.engagement.service.EngagementService;
import com.example.bookstore.model.User;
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

@Tag(name = "Favorites management", description = "Endpoints for user favorites")
@RequiredArgsConstructor
@RestController
@RequestMapping("/favorites")
public class FavoriteController {
    private final EngagementService engagementService;

    @Operation(summary = "Get favorite books", description = "Retrieve favorite books of user")
    @PreAuthorize("hasAuthority('USER')")
    @GetMapping
    public List<BookDto> getFavorites(@AuthenticationPrincipal User user) {
        return engagementService.getFavorites(user.getId());
    }

    @Operation(summary = "Add favorite book", description = "Add a book to user favorites")
    @PreAuthorize("hasAuthority('USER')")
    @PostMapping("/{bookId}")
    @ResponseStatus(HttpStatus.CREATED)
    public void addFavorite(@AuthenticationPrincipal User user, @PathVariable Long bookId) {
        engagementService.addFavorite(user.getId(), bookId);
    }

    @Operation(summary = "Remove favorite book", description = "Remove book from user favorites")
    @PreAuthorize("hasAuthority('USER')")
    @DeleteMapping("/{bookId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFavorite(@AuthenticationPrincipal User user, @PathVariable Long bookId) {
        engagementService.removeFavorite(user.getId(), bookId);
    }
}
