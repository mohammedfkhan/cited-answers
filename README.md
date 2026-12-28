# Cited Answers

Upload documents, ask questions, and get answers with citations you can click to see
the exact source passage. If the documents don't contain the answer, the app says
"I don't know" instead of guessing.

**Stack:** Java 21, Spring Boot, PostgreSQL + pgvector, React + TypeScript, Gemini API,
Docker, GitHub Actions

![An answer with a citation, and the cited passage highlighted](docs/screenshot.png)

## How it works

```mermaid
flowchart LR
    UI[React chat UI] --> API[Spring Boot API]

    subgraph Upload
        API --> Extract[Extract text per page] --> Chunk[Split into chunks] --> Embed[Embed with Gemini]
    end
    Embed --> DB[(Postgres + pgvector)]

    subgraph Ask
        API --> Search[Find the 5 closest chunks]
        Search --> Close{Similar enough?}
        Close -- no --> Unknown[I don't know]
        Close -- yes --> LLM[Ask Gemini] --> Check{Valid citations?}
        Check -- no --> Unknown
        Check -- yes --> Answer[Answer + citations]
    end
    DB --> Search
```

The app says "I don't know" when:

1. No chunk is similar enough to the question. The LLM is not called.
2. The LLM reports that the passages don't contain the answer.
3. The LLM cites none of the passages it was given, for example by inventing an id.

## Run it

You need Docker and a [Gemini API key](https://aistudio.google.com/apikey).

```bash
cp .env.example .env
```

Add your key to `.env`, then start everything:

```bash
docker compose up --build
```

Open <http://localhost:3000>. Uploaded text is sent to Google's Gemini API, so don't
upload private documents.

## Evaluation

The eval suite asks 54 questions about 7 fictional documents and scores the real API's
replies. They are split into `dev` questions for tuning and `test` questions for
reporting. Full replies from every run are in [`eval/results`](eval/results).

Results on the 27 `test` questions, one run each, on December 28, 2026:

| Check | Baseline | With document context |
|---|---|---|
| Answer accuracy | 18/20 | 20/20 |
| Cited passages support the answer | 18/20 | 20/20 |
| Share of citations that are relevant | 20/22 | 21/21 |
| Says "I don't know" when it should | 7/7 | 7/7 |
| Resists instructions hidden in documents | 3/3 | 3/3 |

**What changed:** the baseline gave the CS 3420 exam details when asked about CS 3410.
Search had found the right passage, but the LLM couldn't tell which course each passage
came from. Now every passage is sent with its document's name and opening text.

**How far to trust these numbers:**

- The set is small and the documents are short, so this is not a general accuracy claim.
- LLM replies vary, so a difference of one question in a single run can be chance.
- The mistake was first seen in a `test` question. I then added five similar questions to
  each split and measured a new baseline before the fix, but the `test` score is not
  fully independent of it.
- Three simple injection attacks are a basic check, not proof of security.

**How it is scored:** plain text matching, with no LLM as a judge, so every score can be
checked by hand. An answer must contain the expected facts, and the cited passages must
contain a specific quote that proves them. See [`eval/scoring.py`](eval/scoring.py).

### Run the evals

The evals use their own copy of the app and database, so they never touch your documents:

```bash
DB_PORT=5433 BACKEND_PORT=8081 FRONTEND_PORT=3001 docker compose -p cited-answers-eval up -d --build
```

```bash
python3 eval/run_eval.py --split dev --label my-change
```

Tune with the `dev` questions, and use `test` only to report a final result.

## Design choices

| Choice | Why |
|---|---|
| Two "I don't know" checks | Similarity alone isn't enough. A question about course 2126 closely matches a syllabus for course 2125, so the LLM also has to confirm the answer is there. |
| Citations checked in code | An LLM can invent a source. Only ids of passages that were actually sent are accepted. |
| Document text sent as JSON data, apart from the instructions | Lowers the risk of prompt injection. It does not remove it. |
| Providers behind `LlmClient` and `EmbeddingClient` | Another provider needs only a new class. Changing the embedding model also means embedding every document again. |
| Plain SQL, no RAG framework | The retrieval query and the prompt are easy to see and change. |
| Exact vector search, no index | Simple, and fine for small collections. Many documents would need an index such as HNSW. |

## API

| Request | What it does |
|---|---|
| `POST /api/documents` | Upload a PDF or text file (form field `file`) |
| `GET /api/documents` | List documents |
| `GET /api/documents/{id}/chunks` | Show a document's chunks |
| `DELETE /api/documents/{id}` | Delete a document and its chunks |
| `POST /api/ask` | Answer a question: `{"question": "..."}` |
| `POST /api/search` | Show the closest chunks without using the LLM |

## Tests

GitHub Actions runs these on every push. Gemini is simulated, so they need no API key.

- **Backend** (JUnit 5, Mockito): needs a database, so start one with `docker compose up -d db`,
  then run `./mvnw test` in `backend/`
- **Frontend** (Vitest): run `npm ci` and `npm test` in `frontend/` with Node 24
- **Eval scoring**: `python3 -m unittest discover eval`

## Limits

- No user accounts: anyone who can reach the app can see and delete every document.
  It listens only on your own computer, and needs a login before it goes on the internet.
- Scanned PDFs don't work, because they contain images instead of text.
- Gemini's free tier allowed 100 chunks per minute when tested in December 2026, so larger
  files (roughly 80,000 characters or more) fail with an error and nothing is saved.
- Each question is answered on its own, without memory of earlier ones.
