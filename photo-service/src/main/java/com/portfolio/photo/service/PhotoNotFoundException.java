package com.portfolio.photo.service;

import java.util.UUID;

public class PhotoNotFoundException extends RuntimeException {
    public PhotoNotFoundException(UUID id) {
        super("Fotografía no encontrada: " + id);
    }
}
