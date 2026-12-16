# Cited Answers

A document assistant that will answer questions with citations to the exact
source passages, and say "I don't know" when the documents don't have the answer.

**Status:** in progress. You can upload PDF and text files, which are split
into chunks and stored. Embeddings and question answering are not built yet.

## Run it

Requires Docker.

```bash
cp .env.example .env
docker compose up --build
```

Then check that the API and database are up:

```bash
curl http://localhost:8080/actuator/health
```

## Upload a document

PDF (with selectable text) and UTF-8 `.txt` files, up to 10 MB:

```bash
curl -F "file=@/path/to/file.pdf" http://localhost:8080/api/documents
```

See its chunks, using the `documentId` from the response:

```bash
curl http://localhost:8080/api/documents/1/chunks
```

Each page is split into chunks of up to 1,000 characters. Neighbouring chunks
share about 200 characters, so a sentence on a boundary isn't lost.

## Stack

Java 21, Spring Boot, PostgreSQL with pgvector, Flyway, PDFBox, Docker Compose.
