package com.portfolio.photo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.portfolio.photo.config.PhotoProperties;
import com.portfolio.photo.domain.Photo;
import com.portfolio.photo.dto.PhotoResponse;
import com.portfolio.photo.dto.PhotoUrlResponse;
import com.portfolio.photo.repository.PhotoRepository;
import com.portfolio.photo.storage.PhotoStorage;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;

class PhotoServiceTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0, 1, 2, 3};

    private final PhotoRepository repository = mock(PhotoRepository.class);
    private final PhotoStorage storage = mock(PhotoStorage.class);
    private final PhotoProperties props =
            new PhotoProperties("bucket", "eu-west-1", null, Duration.ofMinutes(15), 1024);
    private PhotoService service;

    @BeforeEach
    void setUp() {
        service = new PhotoService(repository, storage, props);
    }

    private MockMultipartFile png() {
        return new MockMultipartFile("file", "holiday.png", "image/png", PNG);
    }

    private Photo storedPhoto(String owner) {
        return new Photo(owner, "Title", null, "a.png", "image/png", 10, owner + "/key.png");
    }

    // ---------- upload ----------

    @Test
    void uploadStoresObjectUnderOwnerPrefixAndSavesMetadata() {
        when(repository.save(any(Photo.class))).thenAnswer(i -> i.getArgument(0));

        PhotoResponse response = service.upload("alice", png(), "  Holidays ", "Beach");

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(storage).upload(key.capture(), any(), eq((long) PNG.length), eq("image/png"));
        assertThat(key.getValue()).startsWith("alice/").endsWith(".png");

        ArgumentCaptor<Photo> saved = ArgumentCaptor.forClass(Photo.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getStorageKey()).isEqualTo(key.getValue());
        assertThat(saved.getValue().getOwnerUsername()).isEqualTo("alice");
        assertThat(response.title()).isEqualTo("Holidays");
        assertThat(response.originalFilename()).isEqualTo("holiday.png");
    }

    @Test
    void uploadSanitizesOriginalFilenamePath() {
        when(repository.save(any(Photo.class))).thenAnswer(i -> i.getArgument(0));
        MockMultipartFile file = new MockMultipartFile("file", "../../etc/evil.png", "image/png", PNG);

        PhotoResponse response = service.upload("alice", file, "t", null);

        assertThat(response.originalFilename()).isEqualTo("evil.png");
    }

    @Test
    void uploadRejectsEmptyFile() {
        MockMultipartFile empty = new MockMultipartFile("file", "a.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> service.upload("alice", empty, "t", null))
                .isInstanceOf(InvalidPhotoException.class);
        verify(storage, never()).upload(anyString(), any(), anyLong(), anyString());
    }

    @Test
    void uploadRejectsFileLargerThanLimit() {
        MockMultipartFile big = new MockMultipartFile("file", "a.png", "image/png", new byte[2048]);

        assertThatThrownBy(() -> service.upload("alice", big, "t", null))
                .isInstanceOf(InvalidPhotoException.class)
                .hasMessageContaining("tamaño máximo");
    }

    @Test
    void uploadRejectsUnsupportedContentType() {
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", PNG);

        assertThatThrownBy(() -> service.upload("alice", pdf, "t", null))
                .isInstanceOf(UnsupportedPhotoTypeException.class);
        verify(storage, never()).upload(anyString(), any(), anyLong(), anyString());
    }

    @Test
    void uploadRejectsContentThatDoesNotMatchDeclaredType() {
        // declara image/png pero el contenido es texto
        MockMultipartFile fake = new MockMultipartFile("file", "a.png", "image/png", "not an image at all".getBytes());

        assertThatThrownBy(() -> service.upload("alice", fake, "t", null))
                .isInstanceOf(InvalidPhotoException.class)
                .hasMessageContaining("no corresponde");
        verify(storage, never()).upload(anyString(), any(), anyLong(), anyString());
    }

    @Test
    void uploadRemovesObjectFromStorageWhenDatabaseFails() {
        when(repository.save(any(Photo.class))).thenThrow(new IllegalStateException("db down"));

        assertThatThrownBy(() -> service.upload("alice", png(), "t", null))
                .isInstanceOf(IllegalStateException.class);

        ArgumentCaptor<String> uploaded = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> deleted = ArgumentCaptor.forClass(String.class);
        verify(storage).upload(uploaded.capture(), any(), anyLong(), anyString());
        verify(storage).delete(deleted.capture());
        assertThat(deleted.getValue()).isEqualTo(uploaded.getValue());
    }

    // ---------- list / get ----------

    @Test
    void listReturnsOnlyPhotosOfTheOwner() {
        PageRequest pageable = PageRequest.of(0, 20);
        Page<Photo> page = new PageImpl<>(List.of(storedPhoto("alice")), pageable, 1);
        when(repository.findByOwnerUsername("alice", pageable)).thenReturn(page);

        Page<PhotoResponse> result = service.list("alice", pageable);

        assertThat(result.getContent()).hasSize(1);
        verify(repository).findByOwnerUsername("alice", pageable);
    }

    @Test
    void getReturnsNotFoundForPhotoOfAnotherUser() {
        UUID id = UUID.randomUUID();
        when(repository.findByIdAndOwnerUsername(id, "mallory")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get("mallory", id)).isInstanceOf(PhotoNotFoundException.class);
    }

    // ---------- presigned url ----------

    @Test
    void presignedUrlUsesStorageKeyAndConfiguredExpiry() {
        Photo photo = storedPhoto("alice");
        when(repository.findByIdAndOwnerUsername(photo.getId(), "alice")).thenReturn(Optional.of(photo));
        when(storage.presignedGetUrl(photo.getStorageKey(), Duration.ofMinutes(15)))
                .thenReturn("https://bucket.s3.amazonaws.com/signed");

        PhotoUrlResponse response = service.presignedUrl("alice", photo.getId());

        assertThat(response.url()).isEqualTo("https://bucket.s3.amazonaws.com/signed");
        assertThat(response.expiresInSeconds()).isEqualTo(900);
    }

    // ---------- delete ----------

    @Test
    void deleteRemovesObjectAndMetadata() {
        Photo photo = storedPhoto("alice");
        when(repository.findByIdAndOwnerUsername(photo.getId(), "alice")).thenReturn(Optional.of(photo));

        service.delete("alice", photo.getId());

        verify(storage).delete(photo.getStorageKey());
        verify(repository).delete(photo);
    }

    @Test
    void deleteOfForeignPhotoTouchesNothing() {
        UUID id = UUID.randomUUID();
        when(repository.findByIdAndOwnerUsername(id, "mallory")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete("mallory", id)).isInstanceOf(PhotoNotFoundException.class);
        verify(storage, never()).delete(anyString());
        verify(repository, never()).delete(any(Photo.class));
    }
}
