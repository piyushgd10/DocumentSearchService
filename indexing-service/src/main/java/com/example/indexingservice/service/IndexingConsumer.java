package com.example.indexingservice.service;

import com.example.indexingservice.event.DocCreatedEvent;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch.core.IndexRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Service
public class IndexingConsumer {

    private static final Logger log = LoggerFactory.getLogger(IndexingConsumer.class);

    private final DocMetadataService metadataService;
    private final S3Client s3Client;
    private final String bucketName;
    private final ObjectMapper objectMapper;
    private final OpenSearchClient openSearchClient;

    public IndexingConsumer(DocMetadataService metadataService,
                            S3Client s3Client,
                            @Value("${aws.s3.bucket-name}") String bucketName,
                            ObjectMapper objectMapper,
                            OpenSearchClient openSearchClient) {
        this.metadataService = metadataService;
        this.s3Client = s3Client;
        this.bucketName = bucketName;
        this.objectMapper = objectMapper;
        this.openSearchClient = openSearchClient;
    }

    @KafkaListener(topics = "doc_created_event", groupId = "indexing-service")
    public void consume(String message) {
        try {
            DocCreatedEvent event = objectMapper.readValue(message, DocCreatedEvent.class);
            log.info("Received doc_created_event for docId={}, tenantId={}", event.docId(), event.tenantId());

            metadataService.updateStatus(event.docId(), "INDEXING");
            log.info("Updated status to INDEXING for docId={}", event.docId());

            String content = fetchFileContent(event.s3Key());
            log.info("Fetched file content for docId={}, length={}", event.docId(), content.length());

            boolean indexed = indexDocument(event.tenantId(), event.docId(), content);

            if (indexed) {
                metadataService.updateStatus(event.docId(), "READY");
                log.info("Indexed and updated status to READY for docId={}", event.docId());
            }
        } catch (Exception e) {
            log.error("Failed to process doc_created_event: {}", e.getMessage(), e);
        }
    }

    private boolean indexDocument(String tenantId, String docId, String content) {
        String indexName = "doc_" + tenantId.toLowerCase();

        try {
            IndexRequest<Map<String, String>> request = IndexRequest.of(i -> i
                    .index(indexName)
                    .id(docId)
                    .document(Map.of("docId", docId, "content", content))
            );

            openSearchClient.index(request);
            log.info("Indexed docId={} into index={}", docId, indexName);
            return true;
        } catch (Exception e) {
            metadataService.updateStatus(docId, "FAILED");
            log.error("Failed to index docId={} into index={}: {}", docId, indexName, e.getMessage(), e);
        }
        return false;
    }

    private String fetchFileContent(String s3Key) {
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .build();

        try (InputStream inputStream = s3Client.getObject(request)) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("Failed to fetch file from S3 key={}: {}", s3Key, e.getMessage());
            return "";
        }
    }
}
