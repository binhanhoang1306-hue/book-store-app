package com.example.bookstore.dto.admin;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record AdminStatsDto(
        BigDecimal totalRevenue,
        Map<String, Long> ordersByStatus,
        long bookCount,
        long userCount,
        List<TopBookDto> topSellingBooks,
        List<DailyRevenueDto> recentRevenue
) {
}
