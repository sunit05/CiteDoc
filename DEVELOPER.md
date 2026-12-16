# RAG App — Developer Guide

Spring Boot scaffold for document upload in a future RAG pipeline. This pass covers **upload + status only**. Chunking, embeddings, and vector search are not implemented yet.

## Stack

| Piece | Version / choice | Role |
| --- | --- | --- |
| Java | 17 | Language |
| Spring Boot | 3.4.5 | App framework |
| Spring Web | starter | REST + multipart |
| Spring Validation | starter | Bean validation support |
| Spring Data JPA | starter | Document metadata persistence |
| PostgreSQL driver | runtime | JDBC |
| Spring AI | 1.0.0 (BOM) | Present for later RAG work |
| `spring-ai-starter-vector-store-pgvector` | via BOM | On classpath; **auto-config excluded** until embeddings are wired |
| Docker Compose | `pgvector/pgvector:pg16` | Postgres with pgvector extension |
| Tests | `spring-boot-starter-test` | MockMvc controller tests |

Build tool: **Maven** (`pom.xml`).

## Architecture (current)

```
Client
  │
  ├─ POST /documents (multipart file)
  │     → validate size/type
  │     → save under ./uploads/{documentId}/
  │     → persist row with status PROCESSING
  │     → 201 DocumentResponse
  │
  └─ GET /documents/{id}
        → load metadata
        → 200 DocumentResponse or 404
```

Key packages under `com.rag.app.document`:

- `DocumentController` — HTTP API
- `DocumentService` — validation + orchestration (constructor injection)
- `FileStorageService` — disk writes
- `DocumentEntity` / `DocumentRepository` — JPA metadata
- `dto.DocumentResponse` — response record
- `exception.GlobalExceptionHandler` — `400` / `404` Problem Details

`RagApplication` excludes `PgVectorStoreAutoConfiguration` so the app starts without an `EmbeddingModel`. Re-enable that auto-config when you add an embedding provider.

## Prerequisites

- JDK 17+
- Maven 3.9+
- Docker (for Postgres/pgvector)

## Local setup

### 1. Start the database

```bash
docker compose up -d
```

Defaults from `docker-compose.yml`:

| Setting | Value |
| --- | --- |
| Host / port | `localhost:5432` |
| Database | `rag` |
| User | `rag` |
| Password | `rag` |
| Image | `pgvector/pgvector:pg16` |

On startup, `src/main/resources/schema.sql` runs `CREATE EXTENSION IF NOT EXISTS vector` (safe to re-run; `continue-on-error` is enabled).

### 2. Run the app

```bash
mvn spring-boot:run
```

App listens on `http://localhost:8080` (Spring Boot default).

### 3. Run tests

```bash
mvn test
```

Controller tests use `@WebMvcTest` + a mocked `DocumentService` (no DB required).

## Configuration

Primary file: [`src/main/resources/application.yml`](src/main/resources/application.yml).

### Datasource

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/rag
    username: rag
    password: rag
```

Override with env vars if needed, for example:

```bash
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/rag
SPRING_DATASOURCE_USERNAME=rag
SPRING_DATASOURCE_PASSWORD=rag
```

### JPA

- `spring.jpa.hibernate.ddl-auto: update` — creates/updates the `documents` table from entities
- `spring.jpa.open-in-view: false`

### Multipart limits (servlet)

```yaml
spring:
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 10MB
```

Keep these aligned with `app.upload.max-file-size-bytes`.

### Upload rules (`app.upload`)

| Property | Default | Meaning |
| --- | --- | --- |
| `app.upload.dir` | `./uploads` | Root directory for stored files |
| `app.upload.max-file-size-bytes` | `10485760` (10 MB) | App-level size check |
| `app.upload.allowed-extensions` | `pdf`, `txt`, `md` | Filename extension allow-list |
| `app.upload.allowed-content-types` | `application/pdf`, `text/plain`, `text/markdown`, `text/x-markdown` | MIME allow-list |

Files are stored at:

```text
{app.upload.dir}/{documentId}/{sanitizedFilename}
```

### Spring AI / pgvector (future)

```yaml
spring:
  ai:
    vectorstore:
      pgvector:
        initialize-schema: false
```

When you enable embeddings later:

1. Remove the `PgVectorStoreAutoConfiguration` exclude from `RagApplication`
2. Add an embedding model starter (ask before adding dependencies)
3. Configure the embedding provider (API key, model name, dimensions)
4. Set `initialize-schema` / index options as needed for pgvector

## API

### Upload a document

```http
POST /documents
Content-Type: multipart/form-data
```

Form field name: `file`

Example:

```bash
curl -X POST http://localhost:8080/documents \
  -F "file=@./sample.pdf;type=application/pdf"
```

**201** response:

```json
{
  "documentId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "status": "PROCESSING"
}
```

**400** if empty, too large, or type not allowed.

### Get document status

```http
GET /documents/{id}
```

Example:

```bash
curl http://localhost:8080/documents/3fa85f64-5717-4562-b3fc-2c963f66afa6
```

**200** with the same `DocumentResponse` shape, or **404** if unknown.

### Status values

| Status | Used now | Meaning |
| --- | --- | --- |
| `PROCESSING` | Yes | Accepted and stored; pipeline not run yet |
| `READY` | Reserved | Intended after successful indexing |
| `FAILED` | Reserved | Intended after processing failure |

## Document metadata (DB)

Table `documents` (via JPA):

| Column | Type | Notes |
| --- | --- | --- |
| `id` | UUID | Primary key / `documentId` |
| `original_filename` | string | Client filename |
| `content_type` | string | Declared MIME type |
| `stored_path` | string | Absolute path on disk |
| `status` | string enum | See above |
| `created_at` | instant | UTC |

## Conventions

- Constructor injection only
- API DTOs as Java records
- Ask before adding Maven dependencies

## Out of scope (this scaffold)

- Text extraction / chunking
- Embedding generation
- Vector similarity search / chat RAG endpoints
- Async processing workers
- Authentication
