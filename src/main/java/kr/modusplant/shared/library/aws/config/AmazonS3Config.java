package kr.modusplant.shared.library.aws.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;
import java.time.Duration;

@Configuration
public class AmazonS3Config {
    @Value("${spring.profiles.active}")
    private String profile;

    @Value("${cloud.wasabi.s3.endpoint}")
    private String endpoint;

    @Value("${cloud.wasabi.s3.region}")
    private String region;

    @Value("${cloud.wasabi.s3.access-key}")
    private String accessKey;

    @Value("${cloud.wasabi.s3.secret-key}")
    private String secretKey;

    @Value("${cloud.wasabi.s3.connection-timeout}")
    private Integer connectionTimeout;

    @Value("${cloud.wasabi.s3.socket-timeout}")
    private Integer socketTimeout;

    @Value("${cloud.wasabi.s3.max-connections}")
    private Integer maxConnections;

    @Value("${cloud.wasabi.s3.connection-max-idle-time}")
    private Integer connectionMaxIdleTime;

    @Value("${cloud.wasabi.s3.connection-ttl}")
    private Integer connectionTimeToLive;

    @Value("${cloud.wasabi.s3.connection-acquisition-timeout}")
    private Integer connectionAcquisitionTimeout;

    @Value("${minio.public-endpoint:#{null}}")
    private String devPublicEndpoint;

    @Value("${minio.upload-endpoint:#{null}}")
    private String uploadEndpoint;

    @Bean
    public S3Client s3Client() {
        AwsBasicCredentials basicCredentials = AwsBasicCredentials.create(accessKey,secretKey);
        return S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(basicCredentials))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                .httpClientBuilder(ApacheHttpClient.builder()
                        .connectionTimeout(Duration.ofSeconds(connectionTimeout))
                        .socketTimeout(Duration.ofSeconds(socketTimeout))
                        .maxConnections(maxConnections)
                        .connectionMaxIdleTime(Duration.ofSeconds(connectionMaxIdleTime))
                        .connectionTimeToLive(Duration.ofSeconds(connectionTimeToLive))
                        .connectionAcquisitionTimeout(Duration.ofSeconds(connectionAcquisitionTimeout)))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                .build();
    }

    @Bean
    @Primary
    public S3Presigner s3Presigner() {
        String targetEndpoint = profile.equals("dev") ? devPublicEndpoint : endpoint;
        return buildS3Presigner(targetEndpoint);
    }

    @Bean
    @Qualifier("uploadS3Presigner")
    public S3Presigner uploadS3Presigner() {
        String targetEndpoint = uploadEndpoint != null ? uploadEndpoint
                : profile.equals("dev") ? devPublicEndpoint : endpoint;
        return buildS3Presigner(targetEndpoint);
    }

    private S3Presigner buildS3Presigner(String targetEndpoint) {
        AwsBasicCredentials basicCredentials = AwsBasicCredentials.create(accessKey, secretKey);
        return S3Presigner.builder()
                .endpointOverride(URI.create(targetEndpoint))
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(basicCredentials))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                .build();
    }
}
