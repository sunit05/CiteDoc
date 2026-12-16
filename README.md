<<<<<<< HEAD
# RAG App

Spring Boot 3 / Java 17 scaffold for a document-based RAG pipeline. This phase supports **document upload and status tracking** only. Chunking, embeddings, and retrieval are not implemented yet.

## Requirements

- JDK 17+
- Maven 3.9+
- Docker

## Quick start

```bash
# Start PostgreSQL with pgvector
docker compose up -d

# Run the application
mvn spring-boot:run
```

The API is available at `http://localhost:8080`.

## API

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/documents` | Multipart upload (`file`). Returns `documentId` with status `PROCESSING`. |
| `GET` | `/documents/{id}` | Returns document status, or `404` if not found. |

```bash
curl -X POST http://localhost:8080/documents \
  -F "file=@./sample.pdf;type=application/pdf"

curl http://localhost:8080/documents/<documentId>
```

Allowed types: **PDF**, **TXT**, **MD** (max **10 MB**).

## Stack

- Spring Boot 3.4, Spring Web, Validation, Data JPA
- PostgreSQL + [pgvector](https://github.com/pgvector/pgvector) via Docker Compose
- Spring AI 1.0 (BOM + pgvector starter on classpath; vector auto-config disabled until embeddings are added)

## Tests

```bash
mvn test
```

## Documentation

See [DEVELOPER.md](DEVELOPER.md) for configuration, architecture, and extension notes.
=======
# CiteDoc
Document upload API for a Spring Boot RAG pipeline (pgvector + Spring AI)
>>>>>>> 925a1a886fa5d6175e7e85ac17c5d924b419ba9d
