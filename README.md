# Cited Answers

A document assistant that will answer questions with citations to the exact
source passages, and say "I don't know" when the documents don't have the answer.

**Status:** in progress. You can upload PDF and text files, which are split
into chunks and stored with embeddings, and search for the passages closest to a
question. LLM answers are not built yet.

## Run it

Requires Docker and a [Gemini API key](https://aistudio.google.com/apikey).

```bash
cp .env.example .env
```

Add your key to `.env`, then start everything:

```bash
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
share about 200 characters, so a sentence on a boundary isn't lost. Each chunk
is stored with a 768-number embedding from Gemini, which represents its meaning.

Uploaded text is sent to Google's Gemini API. When this was tested in December 2026,
its free tier allowed 100 chunks per minute, so larger files (roughly 80,000
characters or more) failed with a 502 error and nothing was saved.

## Search the documents

Returns the five closest chunks with their similarity scores, without using an LLM
to write an answer:

```bash
curl -H "Content-Type: application/json" \
  -d '{"question": "What happens if I miss a lab?"}' \
  http://localhost:8080/api/search
```

Search compares the question with every chunk (cosine similarity). That is exact and
simple, but it would need an index to stay fast with a very large number of chunks.

## Stack

Java 21, Spring Boot, PostgreSQL with pgvector, Flyway, PDFBox, Gemini API, Docker Compose.
