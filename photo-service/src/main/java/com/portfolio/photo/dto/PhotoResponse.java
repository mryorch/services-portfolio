package com.portfolio.photo.dto;

import com.portfolio.photo.domain.Photo;
import java.time.Instant;
import java.util.UUID;

public record PhotoResponse(UUID id, String title, String description, String originalFilename,
                            String contentType, long sizeBytes, Instant uploadedAt) {

    public static PhotoResponse from(Photo p) {
        return new PhotoResponse(p.getId(), p.getTitle(), p.getDescription(), p.getOriginalFilename(),
                p.getContentType(), p.getSizeBytes(), p.getUploadedAt());
    }
}
