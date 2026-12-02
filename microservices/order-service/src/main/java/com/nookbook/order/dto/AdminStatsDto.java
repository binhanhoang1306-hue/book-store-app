package com.nookbook.order.dto;

import java.math.BigDecimal;

public record AdminStatsDto(
        long totalOrders,
        long processingOrders,
        long shippedOrders,
        long deliveredOrders,
        long cancelledOrders,
        BigDecimal totalRevenue,
        long bookCount
) {}
