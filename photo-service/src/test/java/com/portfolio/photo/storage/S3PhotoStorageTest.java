package com.portfolio.photo.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.portfolio.photo.config.PhotoProperties;
import java.io.ByteArrayInputStream;
import java.net.URL;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.ServerSideEncryption;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

class S3PhotoStorageTest {

    private final S3Client s3 = mock(S3Client.class);
    private final S3Presigner presigner = mock(S3Presigner.class);
    private S3PhotoStorage storage;

    @BeforeEach
    void setUp() {
        PhotoProperties props = new PhotoProperties("my-bucket", "eu-west-1", null, Duration.ofMinutes(15), 1024);
        storage = new S3PhotoStorage(s3, presigner, props);
    }

    @Test
    void uploadSendsPutObjectWithBucketKeyContentTypeAndEncryption() {
        storage.upload("alice/photo.png", new ByteArrayInputStream(new byte[] {1, 2, 3}), 3, "image/png");

        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(captor.capture(), any(RequestBody.class));
        PutObjectRequest request = captor.getValue();
        assertThat(request.bucket()).isEqualTo("my-bucket");
        assertThat(request.key()).isEqualTo("alice/photo.png");
        assertThat(request.contentType()).isEqualTo("image/png");
        assertThat(request.serverSideEncryption()).isEqualTo(ServerSideEncryption.AES256);
    }

    @Test
    void uploadWrapsSdkErrorsInStorageException() {
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(S3Exception.builder().message("boom").build());

        assertThatThrownBy(() -> storage.upload("k", new ByteArrayInputStream(new byte[1]), 1, "image/png"))
                .isInstanceOf(StorageException.class);
    }

    @Test
    void deleteSendsDeleteObjectForBucketAndKey() {
        storage.delete("alice/photo.png");

        ArgumentCaptor<DeleteObjectRequest> captor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3).deleteObject(captor.capture());
        assertThat(captor.getValue().bucket()).isEqualTo("my-bucket");
        assertThat(captor.getValue().key()).isEqualTo("alice/photo.png");
    }

    @Test
    void presignedUrlRequestsSignatureForGivenKeyAndDuration() throws Exception {
        PresignedGetObjectRequest presigned = mock(PresignedGetObjectRequest.class);
        when(presigned.url()).thenReturn(new URL("https://my-bucket.s3.amazonaws.com/alice/photo.png?X-Amz-Signature=abc"));
        when(presigner.presignGetObject(any(GetObjectPresignRequest.class))).thenReturn(presigned);

        String url = storage.presignedGetUrl("alice/photo.png", Duration.ofMinutes(5));

        assertThat(url).contains("X-Amz-Signature");
        ArgumentCaptor<GetObjectPresignRequest> captor = ArgumentCaptor.forClass(GetObjectPresignRequest.class);
        verify(presigner).presignGetObject(captor.capture());
        assertThat(captor.getValue().signatureDuration()).isEqualTo(Duration.ofMinutes(5));
        assertThat(captor.getValue().getObjectRequest().key()).isEqualTo("alice/photo.png");
        assertThat(captor.getValue().getObjectRequest().bucket()).isEqualTo("my-bucket");
    }
}
