package com.example.ingestionservice.model;

import java.time.Instant;

public class DocMetadata {

    private String docId;
    private String tenantId;
    private String filename;
    private long filesize;
    private String s3Key;
    private DocStatus status;
    private Instant created;

    public DocMetadata() {}

    public DocMetadata(String docId, String tenantId, String filename, long filesize, String s3Key, DocStatus status, Instant created) {
        this.docId = docId;
        this.tenantId = tenantId;
        this.filename = filename;
        this.filesize = filesize;
        this.s3Key = s3Key;
        this.status = status;
        this.created = created;
    }

    public String getDocId() { return docId; }
    public void setDocId(String docId) { this.docId = docId; }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public String getFilename() { return filename; }
    public void setFilename(String filename) { this.filename = filename; }

    public long getFilesize() { return filesize; }
    public void setFilesize(long filesize) { this.filesize = filesize; }

    public String getS3Key() { return s3Key; }
    public void setS3Key(String s3Key) { this.s3Key = s3Key; }

    public DocStatus getStatus() { return status; }
    public void setStatus(DocStatus status) { this.status = status; }

    public Instant getCreated() { return created; }
    public void setCreated(Instant created) { this.created = created; }
}
