package com.nookbook.cart.dto;

import jakarta.validation.constraints.Min;

public record UpdateCartItemRequestDto(@Min(1) int quantity) {}
