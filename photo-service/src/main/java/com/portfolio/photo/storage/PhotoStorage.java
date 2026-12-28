package com.portfolio.photo.storage;

import java.io.InputStream;
import java.time.Duration;

/** Abstracción del almacenamiento de objetos: permite testear la lógica sin AWS. */
public interface PhotoStorage {
    void upload(String key, InputStream content, long size, String contentType);
    void delete(String key);
    String presignedGetUrl(String key, Duration expiry);
}
