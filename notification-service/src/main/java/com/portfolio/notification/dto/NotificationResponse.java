package com.portfolio.notification.dto;

import com.portfolio.notification.domain.Channel;
import com.portfolio.notification.domain.Notification;
import com.portfolio.notification.domain.NotificationStatus;
import java.time.Instant;

public record NotificationResponse(
        String id, String customerId, Channel channel, String subject, String message,
        NotificationStatus status, Instant createdAt, Instant readAt) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getCustomerId(), n.getChannel(), n.getSubject(),
                n.getMessage(), n.getStatus(), n.getCreatedAt(), n.getReadAt());
    }
}
