package com.nookbook.engagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateNotificationRequestDto(
        @NotNull Long userId,
        @NotBlank String title,
        @NotBlank String body,
        String kind,
        Long orderId
) {}
