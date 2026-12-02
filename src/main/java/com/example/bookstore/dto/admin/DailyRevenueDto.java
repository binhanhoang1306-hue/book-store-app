package com.example.bookstore.dto.admin;

import java.math.BigDecimal;

public record DailyRevenueDto(
        String date,
        BigDecimal revenue,
        long orderCount
) {
}
