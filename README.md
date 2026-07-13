# Document Ingestion & Search Service

A multi-service application for uploading, indexing, and searching documents. Built with Spring Boot 4.x and Java 17.

## Architecture

```
                         +------------------+
                         |   Upload (HTML)  |
                         +--------+---------+
                                  |
                                  v
+----------------+    +---------------------+    +-----------+
|   Local S3     |<---|  Ingestion Service  |--->| Postgres  |
| (file storage) |    |     (port 8080)     |    | (metadata)|
+----------------+    +----------+----------+    +-----------+
                                 |                     ^
                                 | Kafka event         |
                                 v                     |
                      +---------------------+          |
                      |  Indexing Service   |----------+
                      |    (port 8082)      |
                      +----------+----------+
                                 |
                                 v
                      +---------------------+    +------------------+
                      |    OpenSearch       |<---|  Search Service  |
                      | (full-text index)   |    |   (port 8081)    |
                      +---------------------+    +------------------+
                                                          ^
                                                          |
                                                 +--------+---------+
                                                 |  Search (HTML)   |
                                                 +------------------+
```

## Services

### Ingestion Service (port 8080)

Handles document uploads via a web UI and REST API.

- **HTML page** at `/` for file upload with a required Tenant ID field
- **POST /upload** accepts multipart file with `X-Tenant-Id` header
- Checks for duplicate files (same tenant + filename) before uploading
- Stores file in S3 with key: `<tenantId>/<docId>_<filename>`
- Saves metadata to Postgres (`doc_metadata` table with status tracking)
- Publishes `doc_created_event` to Kafka after successful upload
- **GET /document/{id}** returns document metadata from Postgres
- Auto-creates the S3 bucket and Postgres table on startup

### Indexing Service (port 8082)

Consumes Kafka events and indexes documents into OpenSearch.

- Listens on `doc_created_event` Kafka topic
- Updates document status to `INDEXING` in Postgres
- Fetches file content from S3
- Indexes document into OpenSearch (index: `doc_<tenantId>` lowercase) with `docId` and `content` fields
- Updates status to `READY` on success or `FAILED` on error

### Search Service (port 8081)

Provides full-text search over indexed documents.

- **HTML page** at `/` with search bar and Tenant ID field
- **GET /search?q=<query>** with `X-Tenant-Id` header
- Queries OpenSearch index `doc_<tenantId>` using match query with fuzzy matching (`fuzziness: AUTO`)
- Returns matching documents with `docId` and `content`

## Infrastructure

| Service | Image | Port | Purpose |
|---------|-------|------|---------|
| Local S3 | luofuxiang/local-s3 | 4566 | S3-compatible object storage |
| OpenSearch | opensearchproject/opensearch:2.18.0 | 9200 | Full-text search engine |
| PostgreSQL | postgres:16-alpine | 5432 | Document metadata storage |
| Redis | redis:7-alpine | 6379 | Caching (available for future use) |
| Kafka | apache/kafka:3.8.0 | 9092 | Event streaming (KRaft mode, no ZooKeeper) |

## Prerequisites

- Docker and Docker Compose
- At least 4GB memory allocated to Docker (6GB recommended)
  - If using Colima: `colima start --memory 6 --cpu 4`

## Running

```bash
# Start all services
docker compose up --build

# Start in detached mode
docker compose up --build -d

# View logs
docker compose logs -f ingestionservice
docker compose logs -f indexingservice
docker compose logs -f searchservice

# Stop all services
docker compose down

# Stop and remove volumes (resets all data)
docker compose down -v
```

## Usage

### 1. Upload a document

Open http://localhost:8080, enter a Tenant ID (e.g. `t1234`), select a file, and click Upload.

Or via curl:

```bash
curl -X POST http://localhost:8080/upload \
  -H "X-Tenant-Id: t1234" \
  -F "file=@/path/to/document.txt"
```

### 2. Check document metadata

```bash
curl http://localhost:8080/document/<doc-id>
```

The `status` field progresses: `CREATED` -> `INDEXING` -> `READY` (or `FAILED`).

### 3. Search documents

Open http://localhost:8081, enter the same Tenant ID and a search query.

Or via curl:

```bash
curl -H "X-Tenant-Id: t1234" "http://localhost:8081/search?q=search+engine"
```

## Document Metadata Schema

| Column | Type | Description |
|--------|------|-------------|
| doc_id | VARCHAR(255) | Primary key (UUID) |
| tenant_id | VARCHAR(255) | Tenant identifier |
| filename | VARCHAR(1024) | Original filename |
| filesize | BIGINT | File size in bytes |
| s3_key | VARCHAR(2048) | S3 object key |
| status | VARCHAR(32) | CREATED, INDEXING, READY, FAILED |
| created | TIMESTAMPTZ | Upload timestamp |

## Project Structure

```
.
├── docker-compose.yml          # All services and infrastructure
├── Dockerfile                  # Ingestion service Dockerfile
├── build.gradle                # Ingestion service build
├── src/                        # Ingestion service source
├── indexing-service/           # Indexing service (Kafka consumer)
│   ├── Dockerfile
│   ├── build.gradle
│   └── src/
└── search-service/             # Search service (OpenSearch query)
    ├── Dockerfile
    ├── build.gradle
    └── src/
```
