package com.example.bookstore.controller;

import com.example.bookstore.dto.admin.AdminStatsDto;
import com.example.bookstore.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin management", description = "Endpoints for admin dashboard and statistics")
@RequiredArgsConstructor
@RestController
@RequestMapping("/admin")
public class AdminController {
    private final OrderService orderService;

    @Operation(summary = "Get admin statistics", description = "Retrieve statistics for dashboard")
    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping("/stats")
    public AdminStatsDto getStats() {
        return orderService.getAdminStats();
    }
}
