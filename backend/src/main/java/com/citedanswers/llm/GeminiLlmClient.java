package com.citedanswers.llm;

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

/** Generates text with Google's Gemini API. */
@Component
public class GeminiLlmClient implements LlmClient {

	private static final Logger log = LoggerFactory.getLogger(GeminiLlmClient.class);

	private final RestClient http;

	private final String model;

	public GeminiLlmClient(RestClient.Builder builder, @Value("${gemini.api-key}") String apiKey,
			@Value("${gemini.answer-model}") String model) {
		this.http = builder.baseUrl("https://generativelanguage.googleapis.com/v1beta")
			.defaultHeader("x-goog-api-key", apiKey)
			.build();
		this.model = model;
	}

	@Override
	public String generateJson(String instructions, String input) {
		// Our rules go in the system instruction, separate from untrusted text.
		Request request = new Request(Content.of(instructions), List.of(Content.of(input)),
				new GenerationConfig("application/json"));
		try {
			Response response = http.post()
				.uri("/models/{model}:generateContent", model)
				.contentType(MediaType.APPLICATION_JSON)
				.body(request)
				.retrieve()
				.body(Response.class);
			return firstText(response);
		}
		catch (RestClientException e) {
			log.warn("Gemini answer request failed: {}", e.getMessage());
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"The answer service failed or is over its limit. Try again in a minute", e);
		}
	}

	/** Gemini can return no text, for example when its safety filter blocks a reply. */
	private static String firstText(Response response) {
		if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The answer service returned no answer");
		}
		Content content = response.candidates().getFirst().content();
		if (content == null || content.parts() == null || content.parts().isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The answer service returned no answer");
		}
		return content.parts().getFirst().text();
	}

	// These records mirror the JSON that Gemini sends and receives.

	private record Request(Content systemInstruction, List<Content> contents, GenerationConfig generationConfig) {
	}

	private record GenerationConfig(String responseMimeType) {
	}

	private record Response(List<Candidate> candidates) {
	}

	private record Candidate(Content content) {
	}

	private record Content(List<Part> parts) {

		static Content of(String text) {
			return new Content(List.of(new Part(text)));
		}
	}

	private record Part(String text) {
	}

}
