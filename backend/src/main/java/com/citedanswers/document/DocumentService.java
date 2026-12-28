package com.citedanswers.document;

import java.util.ArrayList;
import java.util.List;

import com.citedanswers.llm.EmbeddingClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Runs the upload steps in order: extract text, split into chunks, embed, store. */
@Service
public class DocumentService {

	private final TextExtractor extractor;

	private final Chunker chunker;

	private final EmbeddingClient embeddingClient;

	private final DocumentRepository repository;

	public DocumentService(TextExtractor extractor, Chunker chunker, EmbeddingClient embeddingClient,
			DocumentRepository repository) {
		this.extractor = extractor;
		this.chunker = chunker;
		this.embeddingClient = embeddingClient;
		this.repository = repository;
	}

	public UploadResult upload(String filename, byte[] file) {
		List<NewChunk> chunks = new ArrayList<>();
		for (Page page : extractor.extract(filename, file)) {
			// Pages are split separately, so every chunk belongs to exactly one page.
			for (String content : chunker.split(page.text())) {
				chunks.add(new NewChunk(page.number(), content));
			}
		}
		if (chunks.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
					"No text found. Scanned PDFs are not supported");
		}
		// Call the slow outside API before saving, so no database transaction waits on it.
		List<float[]> embeddings = embeddingClient.embedDocuments(chunks.stream().map(NewChunk::content).toList());
		long documentId = repository.save(filename, chunks, embeddings);
		return new UploadResult(documentId, filename, chunks.size());
	}

	public List<DocumentSummary> list() {
		return repository.findAll();
	}

	public void delete(long documentId) {
		if (!repository.delete(documentId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
		}
	}

	public List<Chunk> getChunks(long documentId) {
		List<Chunk> chunks = repository.findChunks(documentId);
		if (chunks.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
		}
		return chunks;
	}

	public record UploadResult(long documentId, String filename, int chunkCount) {
	}

}
