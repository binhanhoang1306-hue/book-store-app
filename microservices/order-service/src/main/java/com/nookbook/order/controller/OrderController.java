package com.nookbook.order.controller;

import com.nookbook.order.dto.OrderDto;
import com.nookbook.order.dto.PlaceOrderRequestDto;
import com.nookbook.order.dto.UpdateOrderStatusRequestDto;
import com.nookbook.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Orders", description = "Order placement, history, cancellation, and status updates")
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @Operation(summary = "Place a new order from cart")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto placeOrder(
            @AuthenticationPrincipal Long userId,
            Authentication authentication,
            @RequestBody @Valid PlaceOrderRequestDto req) {
        String authHeader = String.valueOf(authentication.getCredentials());
        return orderService.placeOrder(userId, authHeader, req);
    }

    @Operation(summary = "Get current user's order history")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @GetMapping
    public List<OrderDto> getUserOrders(@AuthenticationPrincipal Long userId) {
        return orderService.getUserOrders(userId);
    }

    @Operation(summary = "Get order details by ID")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @GetMapping("/{id}")
    public OrderDto getOrderById(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id) {
        return orderService.getOrderById(userId, id);
    }

    @Operation(summary = "Cancel a PROCESSING order")
    @PreAuthorize("hasAnyAuthority('USER', 'ADMIN')")
    @PutMapping("/{id}/cancel")
    public OrderDto cancelOrder(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id) {
        return orderService.cancelOrder(userId, id);
    }

    @Operation(summary = "Update order status (Admin)")
    @PreAuthorize("hasAuthority('ADMIN')")
    @PatchMapping("/{id}")
    public OrderDto updateOrderStatus(
            @PathVariable Long id,
            @RequestBody @Valid UpdateOrderStatusRequestDto req) {
        return orderService.updateOrderStatus(id, req.status());
    }
}
