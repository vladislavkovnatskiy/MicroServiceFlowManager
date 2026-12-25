package com.example.FlowManager.config;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class BucketInitializer implements ApplicationRunner {

    private final MinioClient s3Client;
    private final String bucket;

    public BucketInitializer(MinioClient s3Client, @Value("${app.seaweedfs.bucket}") String bucket) {
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!s3Client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            s3Client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            log.info("Bucket {} has been created", bucket);
        } else {
            log.info("Bucket {} already exists", bucket);
        }
    }
}
