package com.nookbook.order.dto;

import com.nookbook.order.model.Order;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequestDto(@NotNull Order.Status status) {}
