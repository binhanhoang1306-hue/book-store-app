package com.nookbook.order.controller;

import com.nookbook.order.dto.AdminStatsDto;
import com.nookbook.order.dto.OrderDto;
import com.nookbook.order.model.Order;
import com.nookbook.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin Orders & Stats", description = "Admin order management and store analytics")
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {
    private final OrderService orderService;

    @Operation(summary = "Get all orders (Admin)")
    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping("/orders")
    public List<OrderDto> getAllOrders(@RequestParam(required = false) Order.Status status) {
        return orderService.getAllOrders(status);
    }

    @Operation(summary = "Get dashboard stats (Admin)")
    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping("/stats")
    public AdminStatsDto getStats() {
        return orderService.getAdminStats();
    }
}
