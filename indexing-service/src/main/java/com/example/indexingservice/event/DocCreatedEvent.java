package com.example.indexingservice.event;

public record DocCreatedEvent(String docId, String tenantId, String filename, long filesize, String s3Key) {
}
