CREATE TABLE documents (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    filename    TEXT        NOT NULL,
    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- A chunk is a short passage of a document. Answers will cite chunks by id.
CREATE TABLE chunks (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    document_id BIGINT NOT NULL REFERENCES documents (id) ON DELETE CASCADE,
    chunk_index INT    NOT NULL, -- position within the document, starting at 0
    page_number INT    NOT NULL, -- starts at 1; text files count as one page
    content     TEXT   NOT NULL,
    UNIQUE (document_id, chunk_index)
);
