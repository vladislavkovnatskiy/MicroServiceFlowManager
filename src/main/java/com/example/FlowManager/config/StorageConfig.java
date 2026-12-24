package com.example.FlowManager.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfig {

    @Bean
    public MinioClient s3Client(
            @Value("${app.seaweedfs.url}") String url,
            @Value("${app.seaweedfs.access-key}") String accessKey,
            @Value("${app.seaweedfs.secret-key}") String secretKey
        ) {

        return MinioClient.builder()
                .endpoint(url)
                .credentials(accessKey, secretKey)
                .region("us-east-1")
                .build();
    }
}
