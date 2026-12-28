package com.citedanswers.llm;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiLlmClientTest {

	private final RestClient.Builder builder = RestClient.builder();

	private final MockRestServiceServer gemini = MockRestServiceServer.bindTo(builder).build();

	private final GeminiLlmClient client = new GeminiLlmClient(builder, "test-key", "test-model");

	@Test
	void sendsInstructionsSeparatelyFromUntrustedInput() {
		gemini.expect(jsonPath("$.systemInstruction.parts[0].text").value("our rules"))
			.andExpect(jsonPath("$.contents[0].parts[0].text").value("document text"))
			.andRespond(withSuccess("{\"candidates\": [{\"content\": {\"parts\": [{\"text\": \"reply\"}]}}]}",
					MediaType.APPLICATION_JSON));

		assertThat(client.generateJson("our rules", "document text")).isEqualTo("reply");
	}

	@Test
	void reportsABadGatewayWhenGeminiReturnsNoText() {
		gemini.expect(jsonPath("$.contents").exists())
			.andRespond(withSuccess("{\"candidates\": []}", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> client.generateJson("rules", "input")).isInstanceOfSatisfying(
				ResponseStatusException.class, e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY));
	}

}
