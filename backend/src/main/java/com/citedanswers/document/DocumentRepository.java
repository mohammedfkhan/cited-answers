package com.citedanswers.document;

import java.util.Arrays;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** All SQL for documents and chunks. The ? placeholders prevent SQL injection. */
@Repository
public class DocumentRepository {

	private final JdbcClient jdbc;

	public DocumentRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	/** One transaction: if anything fails, neither the document nor its chunks are saved. */
	@Transactional
	public long save(String filename, List<NewChunk> chunks, List<float[]> embeddings) {
		long documentId = jdbc.sql("INSERT INTO documents (filename) VALUES (?) RETURNING id")
			.params(filename)
			.query(Long.class)
			.single();
		for (int i = 0; i < chunks.size(); i++) {
			NewChunk chunk = chunks.get(i);
			// pgvector reads an embedding from text such as "[0.1, 0.2]".
			String embedding = Arrays.toString(embeddings.get(i));
			jdbc.sql("""
					INSERT INTO chunks (document_id, chunk_index, page_number, content, embedding)
					VALUES (?, ?, ?, ?, ?::vector)
					""").params(documentId, i, chunk.pageNumber(), chunk.content(), embedding).update();
		}
		return documentId;
	}

	public List<DocumentSummary> findAll() {
		return jdbc.sql("""
				SELECT d.id, d.filename, count(c.id) AS chunk_count
				FROM documents d
				LEFT JOIN chunks c ON c.document_id = d.id
				GROUP BY d.id
				ORDER BY d.id
				""").query(DocumentSummary.class).list();
	}

	/** Also deletes the document's chunks (ON DELETE CASCADE). Returns false if it did not exist. */
	public boolean delete(long documentId) {
		return jdbc.sql("DELETE FROM documents WHERE id = ?").params(documentId).update() == 1;
	}

	public List<Chunk> findChunks(long documentId) {
		return jdbc
			.sql("SELECT id, chunk_index, page_number, content FROM chunks WHERE document_id = ? ORDER BY chunk_index")
			.params(documentId)
			.query(Chunk.class)
			.list();
	}

}
