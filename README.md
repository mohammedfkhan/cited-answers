# Cited Answers

A document assistant that answers questions with citations to the exact source
passages, and says "I don't know" when the documents don't have the answer.

**Status:** in progress. The API can ingest documents and answer questions. The chat
UI, CI, evaluation suite and deployment are not built yet, so answer quality has not
been measured.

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

## Ask a question

```bash
curl -H "Content-Type: application/json" \
  -d '{"question": "What happens if I miss a lab?"}' \
  http://localhost:8080/api/ask
```

The response has `answered` (true or false), the `answer`, and `citations` with the
full text, file name and page number of each cited passage.

The app says "I don't know" when:

1. No passage is similar enough to the question. The LLM is not called.
2. The LLM reports that the passages don't contain the answer.
3. The LLM cites none of the passages it was given, for example by inventing an id.

Document text is sent to the LLM as JSON data, separate from the app's instructions,
and the LLM is told not to follow instructions inside it. This lowers the risk of
prompt injection but does not remove it.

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
