package com.example.ingestionservice.service;

import com.example.ingestionservice.event.DocCreatedEvent;
import com.example.ingestionservice.model.DocMetadata;
import com.example.ingestionservice.model.DocStatus;
import com.example.ingestionservice.repository.DocMetadataRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

@Service
public class DocumentStorageService {

    private static final String TOPIC = "doc_created_event";

    private final S3Client s3Client;
    private final String bucketName;
    private final DocMetadataRepository metadataRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public DocumentStorageService(S3Client s3Client,
                                  @Value("${aws.s3.bucket-name}") String bucketName,
                                  DocMetadataRepository metadataRepository,
                                  KafkaTemplate<String, String> kafkaTemplate,
                                  ObjectMapper objectMapper) {
        this.s3Client = s3Client;
        this.bucketName = bucketName;
        this.metadataRepository = metadataRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public String uploadDocument(String tenantId, MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename();

        if (metadataRepository.existsByTenantIdAndFilename(tenantId, filename)) {
            throw new DuplicateDocumentException(
                    "Document '" + filename + "' already exists for tenant '" + tenantId + "'");
        }

        String docId = UUID.randomUUID().toString();
        String key = tenantId + "/" + docId + "_" + filename;

        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(file.getContentType())
                .build();

        s3Client.putObject(putRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

        DocMetadata metadata = new DocMetadata(docId, tenantId, filename, file.getSize(), key, DocStatus.CREATED, Instant.now());
        metadataRepository.save(metadata);

        DocCreatedEvent event = new DocCreatedEvent(docId, tenantId, filename, file.getSize(), key);
        try {
            String eventJson = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(TOPIC, tenantId, eventJson);
        } catch (JacksonException e) {
            throw new RuntimeException("Failed to serialize event", e);
        }

        return key;
    }
}
