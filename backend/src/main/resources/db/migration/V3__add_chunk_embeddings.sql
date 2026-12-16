-- 768 must match the size requested in GeminiEmbeddingClient.
-- The column allows NULL because chunks uploaded before this migration have no embedding.
ALTER TABLE chunks ADD COLUMN embedding vector(768);
