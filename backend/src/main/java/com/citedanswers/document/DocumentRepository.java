package com.citedanswers.document;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** All SQL for documents and chunks. The ? placeholders prevent SQL injection. */
@Repository
public class DocumentRepository {

	private final JdbcClient jdbc;

	public DocumentRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public long insertDocument(String filename) {
		return jdbc.sql("INSERT INTO documents (filename) VALUES (?) RETURNING id")
			.params(filename)
			.query(Long.class)
			.single();
	}

	public void insertChunk(long documentId, int chunkIndex, int pageNumber, String content) {
		jdbc.sql("INSERT INTO chunks (document_id, chunk_index, page_number, content) VALUES (?, ?, ?, ?)")
			.params(documentId, chunkIndex, pageNumber, content)
			.update();
	}

	public List<Chunk> findChunks(long documentId) {
		return jdbc
			.sql("SELECT id, chunk_index, page_number, content FROM chunks WHERE document_id = ? ORDER BY chunk_index")
			.params(documentId)
			.query(Chunk.class)
			.list();
	}

}
