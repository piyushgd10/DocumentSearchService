package com.example.ingestionservice.repository;

import com.example.ingestionservice.model.DocMetadata;
import com.example.ingestionservice.model.DocStatus;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import jakarta.annotation.PostConstruct;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

@Repository
public class DocMetadataRepository {

    private final JdbcTemplate jdbcTemplate;

    public DocMetadataRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void createTableIfNotExists() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS doc_metadata (
                    doc_id VARCHAR(255) PRIMARY KEY,
                    tenant_id VARCHAR(255) NOT NULL,
                    filename VARCHAR(1024) NOT NULL,
                    filesize BIGINT NOT NULL,
                    s3_key VARCHAR(2048) NOT NULL,
                    status VARCHAR(32) NOT NULL DEFAULT 'CREATED',
                    created TIMESTAMPTZ NOT NULL DEFAULT NOW()
                )
                """);
    }

    public boolean existsByTenantIdAndFilename(String tenantId, String filename) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM doc_metadata WHERE tenant_id = ? AND filename = ?",
                Integer.class, tenantId, filename);
        return count != null && count > 0;
    }

    public void save(DocMetadata metadata) {
        jdbcTemplate.update(
                "INSERT INTO doc_metadata (doc_id, tenant_id, filename, filesize, s3_key, status, created) VALUES (?, ?, ?, ?, ?, ?, ?)",
                metadata.getDocId(), metadata.getTenantId(), metadata.getFilename(),
                metadata.getFilesize(), metadata.getS3Key(), metadata.getStatus().name(),
                java.sql.Timestamp.from(metadata.getCreated()));
    }

    public Optional<DocMetadata> findById(String docId) {
        try {
            DocMetadata metadata = jdbcTemplate.queryForObject(
                    "SELECT doc_id, tenant_id, filename, filesize, s3_key, status, created FROM doc_metadata WHERE doc_id = ?",
                    (rs, rowNum) -> mapRow(rs),
                    docId);
            return Optional.ofNullable(metadata);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    private DocMetadata mapRow(ResultSet rs) throws SQLException {
        DocMetadata metadata = new DocMetadata();
        metadata.setDocId(rs.getString("doc_id"));
        metadata.setTenantId(rs.getString("tenant_id"));
        metadata.setFilename(rs.getString("filename"));
        metadata.setFilesize(rs.getLong("filesize"));
        metadata.setS3Key(rs.getString("s3_key"));
        metadata.setStatus(DocStatus.valueOf(rs.getString("status")));
        metadata.setCreated(rs.getTimestamp("created").toInstant());
        return metadata;
    }
}
