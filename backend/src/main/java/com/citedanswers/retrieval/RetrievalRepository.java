package com.citedanswers.retrieval;

import java.util.Arrays;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Finds the chunks whose embeddings are closest to a question's embedding. */
@Repository
public class RetrievalRepository {

	private final JdbcClient jdbc;

	public RetrievalRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public List<RetrievedChunk> findClosest(float[] questionEmbedding, int limit) {
		// <=> is pgvector's cosine distance (smaller is closer), so 1 - distance is similarity.
		return jdbc.sql("""
				SELECT c.id, c.document_id, d.filename, left(first.content, 200) AS document_start,
				       c.page_number, c.content,
				       1 - (c.embedding <=> :question::vector) AS similarity
				FROM chunks c
				JOIN documents d ON d.id = c.document_id
				JOIN chunks first ON first.document_id = c.document_id AND first.chunk_index = 0
				WHERE c.embedding IS NOT NULL
				ORDER BY c.embedding <=> :question::vector
				LIMIT :limit
				""")
			.param("question", Arrays.toString(questionEmbedding))
			.param("limit", limit)
			.query(RetrievedChunk.class)
			.list();
	}

}
