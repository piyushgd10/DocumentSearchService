package com.example.ingestionservice.event;

public record DocCreatedEvent(String docId, String tenantId, String filename, long filesize, String s3Key) {
}
