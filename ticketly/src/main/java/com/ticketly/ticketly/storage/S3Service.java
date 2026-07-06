package com.ticketly.ticketly.storage;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class S3Service {
    private final S3Client s3Client;
    private final String bucketName;
    public S3Service(S3Client s3Client, @Value("${spring.cloud.aws.s3.bucket}") String bucketName) {
        this.s3Client = s3Client;
        this.bucketName = bucketName;
    }

    public String uploadPdf(String key, byte[] data) {
        s3Client.putObject(
                PutObjectRequest.builder().bucket(bucketName).key(key)
                        .contentType("application/pdf")
                        .build(),
                RequestBody.fromBytes(data)
        );

        return key;
    }

    public byte[] downloadPdf(String key) {
        return s3Client
                .getObjectAsBytes(
                        GetObjectRequest.builder().bucket(bucketName).key(key).build()
                ).asByteArray();
    }
}
