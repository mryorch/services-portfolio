package com.portfolio.notification.dto;

import com.portfolio.notification.domain.Channel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record NotificationRequest(
        @NotNull UUID customerId,
        @NotNull Channel channel,
        @NotBlank @Size(max = 150) String subject,
        @NotBlank @Size(max = 2000) String message) {
}
