package com.portfolio.photo.config;

import java.net.URI;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/**
 * En AWS usa la cadena de credenciales por defecto (rol de IAM del pod/EC2, variables de entorno, etc.).
 * Con endpoint personalizado (LocalStack) usa credenciales de prueba y path-style.
 */
@Configuration
public class S3Config {

    @Bean
    S3Client s3Client(PhotoProperties props) {
        S3ClientBuilder builder = S3Client.builder().region(Region.of(props.region()));
        if (props.hasCustomEndpoint()) {
            builder.endpointOverride(URI.create(props.endpoint()))
                   .forcePathStyle(true)
                   .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("test", "test")));
        }
        return builder.build();
    }

    @Bean
    S3Presigner s3Presigner(PhotoProperties props) {
        S3Presigner.Builder builder = S3Presigner.builder().region(Region.of(props.region()));
        if (props.hasCustomEndpoint()) {
            builder.endpointOverride(URI.create(props.endpoint()))
                   .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                   .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("test", "test")));
        }
        return builder.build();
    }
}
