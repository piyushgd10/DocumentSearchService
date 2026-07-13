package com.example.indexingservice.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class DocMetadataService {

    private final JdbcTemplate jdbcTemplate;

    public DocMetadataService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void updateStatus(String docId, String status) {
        jdbcTemplate.update("UPDATE doc_metadata SET status = ? WHERE doc_id = ?", status, docId);
    }
}
