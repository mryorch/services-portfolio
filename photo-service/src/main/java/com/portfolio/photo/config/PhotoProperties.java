package com.portfolio.photo.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "photos")
public record PhotoProperties(
        String bucket,
        String region,
        String endpoint,
        @DefaultValue("15m") Duration presignExpiry,
        @DefaultValue("10485760") long maxSizeBytes) {

    public boolean hasCustomEndpoint() {
        return endpoint != null && !endpoint.isBlank();
    }
}
