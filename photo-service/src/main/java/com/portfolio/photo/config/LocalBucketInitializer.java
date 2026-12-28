package com.portfolio.photo.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;

/** Solo para desarrollo local: crea el bucket en LocalStack si no existe (activo si photos.endpoint tiene valor). */
@Component
@ConditionalOnExpression("!'${photos.endpoint:}'.isEmpty()")
public class LocalBucketInitializer implements ApplicationRunner {

    private final S3Client s3;
    private final PhotoProperties props;

    public LocalBucketInitializer(S3Client s3, PhotoProperties props) {
        this.s3 = s3;
        this.props = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            s3.headBucket(HeadBucketRequest.builder().bucket(props.bucket()).build());
        } catch (NoSuchBucketException e) {
            s3.createBucket(CreateBucketRequest.builder().bucket(props.bucket()).build());
        }
    }
}
