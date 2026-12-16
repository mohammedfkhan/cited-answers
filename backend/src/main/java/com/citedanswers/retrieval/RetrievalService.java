package com.citedanswers.retrieval;

import java.util.List;

import com.citedanswers.llm.EmbeddingClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Turns a question into an embedding and finds the most similar chunks. */
@Service
public class RetrievalService {

	/** How many chunks to return. A starting guess that the evals will test. */
	private static final int TOP_K = 5;

	private static final int MAX_QUESTION_CHARS = 1000;

	private final EmbeddingClient embeddingClient;

	private final RetrievalRepository repository;

	public RetrievalService(EmbeddingClient embeddingClient, RetrievalRepository repository) {
		this.embeddingClient = embeddingClient;
		this.repository = repository;
	}

	public List<RetrievedChunk> search(String question) {
		if (question == null || question.isBlank() || question.length() > MAX_QUESTION_CHARS) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"The question must be between 1 and " + MAX_QUESTION_CHARS + " characters");
		}
		return repository.findClosest(embeddingClient.embedQuery(question), TOP_K);
	}

}
