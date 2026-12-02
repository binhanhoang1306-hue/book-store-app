package com.example.bookstore.service;

import com.example.bookstore.dto.admin.AdminStatsDto;
import com.example.bookstore.dto.common.PageDto;
import com.example.bookstore.dto.order.OrderDto;
import com.example.bookstore.dto.order.OrderRequestDto;
import com.example.bookstore.dto.order.OrderUpdateRequestDto;
import com.example.bookstore.dto.orderitem.OrderItemDto;
import com.example.bookstore.model.Order;
import com.example.bookstore.model.User;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface OrderService {
    OrderDto createOrder(User user, OrderRequestDto requestDto);

    PageDto<OrderDto> getOrderHistory(Long userId, Pageable pageable);

    List<OrderItemDto> getOrderItemsBySpecificOrder(
            Long userId,
            Long orderId,
            Pageable pageable
    );

    OrderItemDto getSpecificOrderItem(Long userId, Long orderId, Long id);

    OrderDto updateOrder(Long id, OrderUpdateRequestDto requestDto);

    OrderDto cancelOrder(User user, Long orderId);

    PageDto<OrderDto> getAdminOrders(Order.Status status, String query, Pageable pageable);

    AdminStatsDto getAdminStats();
}
