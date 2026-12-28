package com.portfolio.notification.domain;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.TimeToLive;
import org.springframework.data.redis.core.index.Indexed;

/** Se persiste como hash de Redis con TTL; customerId está indexado para consultar por cliente. */
@RedisHash("notification")
public class Notification {

    @Id
    private String id;

    @Indexed
    private String customerId;

    private Channel channel;
    private String subject;
    private String message;
    private NotificationStatus status;
    private Instant createdAt;
    private Instant readAt;

    @TimeToLive
    private Long ttlSeconds;

    protected Notification() { }

    public Notification(String customerId, Channel channel, String subject, String message, long ttlSeconds) {
        this.customerId = customerId;
        this.channel = channel;
        this.subject = subject;
        this.message = message;
        this.status = NotificationStatus.PENDING;
        this.createdAt = Instant.now();
        this.ttlSeconds = ttlSeconds;
    }

    public void markSent() { this.status = NotificationStatus.SENT; }
    public void markFailed() { this.status = NotificationStatus.FAILED; }

    public void markRead() {
        this.status = NotificationStatus.READ;
        this.readAt = Instant.now();
    }

    public String getId() { return id; }
    public String getCustomerId() { return customerId; }
    public Channel getChannel() { return channel; }
    public String getSubject() { return subject; }
    public String getMessage() { return message; }
    public NotificationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReadAt() { return readAt; }
}
