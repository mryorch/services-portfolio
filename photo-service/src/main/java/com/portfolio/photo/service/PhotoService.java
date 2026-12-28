package com.portfolio.photo.service;

import com.portfolio.photo.config.PhotoProperties;
import com.portfolio.photo.domain.Photo;
import com.portfolio.photo.dto.PhotoResponse;
import com.portfolio.photo.dto.PhotoUrlResponse;
import com.portfolio.photo.repository.PhotoRepository;
import com.portfolio.photo.storage.PhotoStorage;
import com.portfolio.photo.storage.StorageException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PhotoService {

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp", "image/gif", ".gif");

    private final PhotoRepository repository;
    private final PhotoStorage storage;
    private final PhotoProperties props;

    public PhotoService(PhotoRepository repository, PhotoStorage storage, PhotoProperties props) {
        this.repository = repository;
        this.storage = storage;
        this.props = props;
    }

    /** Sube primero a S3 y luego guarda los metadatos; si falla la BD, compensa borrando el objeto. */
    public PhotoResponse upload(String owner, MultipartFile file, String title, String description) {
        validate(file);
        String contentType = file.getContentType();
        String key = owner + "/" + UUID.randomUUID() + EXTENSIONS.get(contentType);

        try (InputStream in = file.getInputStream()) {
            storage.upload(key, in, file.getSize(), contentType);
        } catch (IOException e) {
            throw new StorageException("No se pudo leer el fichero recibido", e);
        }

        try {
            Photo saved = repository.save(new Photo(owner, title.trim(), description,
                    sanitizeFilename(file.getOriginalFilename()), contentType, file.getSize(), key));
            return PhotoResponse.from(saved);
        } catch (RuntimeException e) {
            storage.delete(key);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public Page<PhotoResponse> list(String owner, Pageable pageable) {
        return repository.findByOwnerUsername(owner, pageable).map(PhotoResponse::from);
    }

    @Transactional(readOnly = true)
    public PhotoResponse get(String owner, UUID id) {
        return PhotoResponse.from(findOwned(owner, id));
    }

    @Transactional(readOnly = true)
    public PhotoUrlResponse presignedUrl(String owner, UUID id) {
        Photo photo = findOwned(owner, id);
        String url = storage.presignedGetUrl(photo.getStorageKey(), props.presignExpiry());
        return new PhotoUrlResponse(url, props.presignExpiry().toSeconds());
    }

    @Transactional
    public void delete(String owner, UUID id) {
        Photo photo = findOwned(owner, id);
        storage.delete(photo.getStorageKey());
        repository.delete(photo);
    }

    /** Un usuario que pide la foto de otro recibe 404 (no se revela que existe). */
    private Photo findOwned(String owner, UUID id) {
        return repository.findByIdAndOwnerUsername(id, owner).orElseThrow(() -> new PhotoNotFoundException(id));
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidPhotoException("El fichero está vacío");
        }
        if (file.getSize() > props.maxSizeBytes()) {
            throw new InvalidPhotoException("El fichero supera el tamaño máximo de " + props.maxSizeBytes() + " bytes");
        }
        String contentType = file.getContentType();
        if (contentType == null || !EXTENSIONS.containsKey(contentType)) {
            throw new UnsupportedPhotoTypeException("Tipo no soportado: " + contentType
                    + ". Permitidos: " + EXTENSIONS.keySet());
        }
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(ImageSignature.HEADER_LENGTH);
            if (!ImageSignature.matches(contentType, header)) {
                throw new InvalidPhotoException("El contenido del fichero no corresponde a " + contentType);
            }
        } catch (IOException e) {
            throw new StorageException("No se pudo leer el fichero recibido", e);
        }
    }

    private static String sanitizeFilename(String original) {
        if (original == null) {
            return null;
        }
        String name = StringUtils.getFilename(StringUtils.cleanPath(original));
        return name != null && name.length() > 255 ? name.substring(0, 255) : name;
    }
}
