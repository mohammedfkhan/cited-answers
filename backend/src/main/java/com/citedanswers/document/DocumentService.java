package com.citedanswers.document;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Runs the upload steps in order: extract text, split into chunks, store. */
@Service
public class DocumentService {

	private final TextExtractor extractor;

	private final Chunker chunker;

	private final DocumentRepository repository;

	public DocumentService(TextExtractor extractor, Chunker chunker, DocumentRepository repository) {
		this.extractor = extractor;
		this.chunker = chunker;
		this.repository = repository;
	}

	/** One transaction: if anything fails, neither the document nor its chunks are saved. */
	@Transactional
	public UploadResult upload(String filename, byte[] file) {
		List<Page> pages = extractor.extract(filename, file);
		long documentId = repository.insertDocument(filename);
		int chunkCount = 0;
		for (Page page : pages) {
			// Pages are split separately, so every chunk belongs to exactly one page.
			for (String content : chunker.split(page.text())) {
				repository.insertChunk(documentId, chunkCount, page.number(), content);
				chunkCount++;
			}
		}
		if (chunkCount == 0) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
					"No text found. Scanned PDFs are not supported");
		}
		return new UploadResult(documentId, filename, chunkCount);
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
