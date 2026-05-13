package cz.artcollectionmanager.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

@Configuration
public class S3Config {

    /**
     * Creates a singleton S3Client bean configured from StorageProperties.
     *
     * endpointOverride allows pointing the client at any S3-compatible storage
     * (MinIO locally, Cloudflare R2 in production) without changing application code —
     * only the environment variables differ between environments.
     *
     * Region.of("auto") is recommended by Cloudflare R2 and accepted by MinIO.
     */
    @Bean
    public S3Client s3Client(StorageProperties props) {
        return S3Client.builder()
                .endpointOverride(URI.create(props.getEndpoint()))
                // "auto" is required by Cloudflare R2 and accepted by MinIO.
                .region(Region.of("auto"))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(props.getAccessKey(), props.getSecretKey())
                ))
                .forcePathStyle(props.isPathStyleAccess())
                .build();
    }

    @Bean
    public S3Presigner s3Presigner(StorageProperties props) {
        String presignEndpoint = props.getPublicEndpoint() == null || props.getPublicEndpoint().isBlank()
                ? props.getEndpoint()
                : props.getPublicEndpoint();

        return S3Presigner.builder()
                .endpointOverride(URI.create(presignEndpoint))
                .region(Region.of("auto"))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(props.getAccessKey(), props.getSecretKey())
                ))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(props.isPathStyleAccess())
                        .build())
                .build();
    }
}
