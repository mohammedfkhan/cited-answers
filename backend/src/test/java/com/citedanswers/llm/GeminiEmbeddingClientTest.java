package com.citedanswers.llm;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Runs against a simulated Gemini server, so it needs no key and no network. */
class GeminiEmbeddingClientTest {

	private final RestClient.Builder builder = RestClient.builder();

	private final MockRestServiceServer gemini = MockRestServiceServer.bindTo(builder).build();

	private final GeminiEmbeddingClient client = new GeminiEmbeddingClient(builder, "test-key");

	@Test
	void splitsLargeInputsIntoBatchesOf100AndKeepsOrder() {
		expectBatch(100, 1);
		expectBatch(100, 2);
		expectBatch(50, 3);

		List<float[]> embeddings = client.embedDocuments(Collections.nCopies(250, "text"));

		assertThat(embeddings).hasSize(250);
		assertThat(embeddings.get(0)).containsExactly(1);
		assertThat(embeddings.get(100)).containsExactly(2);
		assertThat(embeddings.get(249)).containsExactly(3);
		gemini.verify();
	}

	@Test
	void reportsABadGatewayWhenOverTheRateLimit() {
		gemini.expect(header("x-goog-api-key", "test-key")).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

		assertThatThrownBy(() -> client.embedQuery("question")).isInstanceOfSatisfying(ResponseStatusException.class,
				e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY));
	}

	/** Expects one request with this many texts, and replies with the same value for each. */
	private void expectBatch(int size, int value) {
		String embeddings = String.join(",", Collections.nCopies(size, "{\"values\": [" + value + "]}"));
		gemini.expect(jsonPath("$.requests.length()").value(size))
			.andRespond(withSuccess("{\"embeddings\": [" + embeddings + "]}", MediaType.APPLICATION_JSON));
	}

}
