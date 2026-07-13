package com.example.ingestionservice.controller;

import com.example.ingestionservice.model.DocMetadata;
import com.example.ingestionservice.repository.DocMetadataRepository;
import com.example.ingestionservice.service.DocumentStorageService;
import com.example.ingestionservice.service.DuplicateDocumentException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@Controller
public class DocumentController {

    private final DocumentStorageService storageService;
    private final DocMetadataRepository metadataRepository;

    public DocumentController(DocumentStorageService storageService, DocMetadataRepository metadataRepository) {
        this.storageService = storageService;
        this.metadataRepository = metadataRepository;
    }

    @GetMapping("/")
    public String uploadPage() {
        return "upload";
    }

    @GetMapping("/document/{id}")
    @ResponseBody
    public ResponseEntity<?> getDocument(@PathVariable("id") String id) {
        return metadataRepository.findById(id)
                .<ResponseEntity<?>>map(doc -> ResponseEntity.ok().body(doc))
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Document not found")));
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadDocument(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestParam("file") MultipartFile file) {

        if (tenantId == null || tenantId.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "X-Tenant-Id header is required."));
        }

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Please select a file to upload."));
        }

        try {
            String key = storageService.uploadDocument(tenantId, file);
            return ResponseEntity.ok(Map.of("key", key));
        } catch (DuplicateDocumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Upload failed: " + e.getMessage()));
        }
    }
}
