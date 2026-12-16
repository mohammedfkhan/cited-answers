# Cited Answers

A document assistant that will answer questions with citations to the exact
source passages, and say "I don't know" when the documents don't have the answer.

**Status:** in progress. The backend skeleton and database are set up; upload and
question answering are not built yet.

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

## Stack

Java 21, Spring Boot, PostgreSQL with pgvector, Flyway, Docker Compose.
