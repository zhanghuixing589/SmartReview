package org.example.smartreview.common.config;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 中文注释：MinioConfig 属于全局配置模块，集中声明框架级 Bean 或安全策略，让业务模块复用统一基础设施。
 */
@Slf4j
@Configuration
public class MinioConfig {

    private final MinioProperties minioProperties;

    public MinioConfig(MinioProperties minioProperties) {
        this.minioProperties = minioProperties;
    }

    @Bean
    @ConditionalOnProperty(prefix = "minio", name = "endpoint")
    public MinioClient minioClient() {

        return MinioClient.builder()
                .endpoint(minioProperties.getEndpoint())
                .credentials(
                        minioProperties.getAccessKey(),
                        minioProperties.getSecretKey()
                )
                .build();
    }

    @PostConstruct
    public void initBucket() {

        if (!Boolean.TRUE.equals(minioProperties.getAutoCreateBucket())) {
            return;
        }

        try {
            MinioClient client = MinioClient.builder()
                    .endpoint(minioProperties.getEndpoint())
                    .credentials(
                            minioProperties.getAccessKey(),
                            minioProperties.getSecretKey()
                    )
                    .build();

            boolean exists = client.bucketExists(
                    BucketExistsArgs.builder()
                            .bucket(minioProperties.getBucketName())
                            .build()
            );

            if (!exists) {
                client.makeBucket(
                        MakeBucketArgs.builder()
                                .bucket(minioProperties.getBucketName())
                                .build()
                );

                log.info("MinIO Bucket 创建成功：{}", minioProperties.getBucketName());
            } else {
                log.info("MinIO Bucket 已存在：{}", minioProperties.getBucketName());
            }

        } catch (Exception e) {
            throw new RuntimeException("初始化 MinIO Bucket 失败", e);
        }
    }

    @Data
    @Configuration
    @ConfigurationProperties(prefix = "minio")
    public static class MinioProperties {

        private String endpoint;

        private String accessKey;

        private String secretKey;

        private String bucketName;

        private Boolean autoCreateBucket = false;
    }
}
