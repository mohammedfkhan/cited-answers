package com.citedanswers.llm;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** Gets embeddings from Google's Gemini API. */
@Component
public class GeminiEmbeddingClient implements EmbeddingClient {

	private static final Logger log = LoggerFactory.getLogger(GeminiEmbeddingClient.class);

	private static final String MODEL = "models/gemini-embedding-2";

	/** Must match the vector(768) column in the chunks table. */
	private static final int DIMENSIONS = 768;

	/** Gemini rejects larger batches. */
	private static final int MAX_BATCH_SIZE = 100;

	private final RestClient http;

	public GeminiEmbeddingClient(RestClient.Builder builder, @Value("${gemini.api-key}") String apiKey) {
		this.http = builder.baseUrl("https://generativelanguage.googleapis.com/v1beta")
			.defaultHeader("x-goog-api-key", apiKey)
			.build();
	}

	@Override
	public List<float[]> embedDocuments(List<String> texts) {
		// This model expects the task to be described in the text itself.
		List<String> inputs = texts.stream().map(text -> "title: none | text: " + text).toList();
		List<float[]> embeddings = new ArrayList<>();
		for (int start = 0; start < inputs.size(); start += MAX_BATCH_SIZE) {
			int end = Math.min(start + MAX_BATCH_SIZE, inputs.size());
			embeddings.addAll(embedBatch(inputs.subList(start, end)));
		}
		return embeddings;
	}

	@Override
	public float[] embedQuery(String question) {
		return embedBatch(List.of("task: search result | query: " + question)).getFirst();
	}

	private List<float[]> embedBatch(List<String> inputs) {
		List<EmbedRequest> requests = inputs.stream()
			.map(input -> new EmbedRequest(MODEL, new Content(List.of(new Part(input))), DIMENSIONS))
			.toList();
		try {
			BatchResponse response = http.post()
				.uri("/" + MODEL + ":batchEmbedContents")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new BatchRequest(requests))
				.retrieve()
				.body(BatchResponse.class);
			return response.embeddings().stream().map(Embedding::values).toList();
		}
		catch (RestClientException e) {
			// Log the real cause for us; the caller only sees a general message.
			log.warn("Gemini embedding request failed: {}", e.getMessage());
			// 502 tells the caller that a service we depend on failed, not their request.
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"The embedding service failed or is over its limit. Try again in a minute", e);
		}
	}

	// These records mirror the JSON that Gemini sends and receives.

	private record BatchRequest(List<EmbedRequest> requests) {
	}

	private record EmbedRequest(String model, Content content, int outputDimensionality) {
	}

	private record Content(List<Part> parts) {
	}

	private record Part(String text) {
	}

	private record BatchResponse(List<Embedding> embeddings) {
	}

	private record Embedding(float[] values) {
	}

}
