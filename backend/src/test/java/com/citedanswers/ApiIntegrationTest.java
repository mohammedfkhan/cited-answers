package com.citedanswers;

import java.util.List;

import com.citedanswers.llm.EmbeddingClient;
import com.citedanswers.llm.LlmClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests the whole API with a real Postgres and a fake Gemini. Transactional means every
 * change is undone after each test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiIntegrationTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcClient jdbc;

	@MockitoBean
	private EmbeddingClient embeddingClient;

	@MockitoBean
	private LlmClient llmClient;

	private long hoursChunkId;

	/** Uploads two documents whose fake embeddings point in different directions. */
	@BeforeEach
	void uploadDocuments() throws Exception {
		when(embeddingClient.embedDocuments(any())).thenReturn(List.of(embedding(0)), List.of(embedding(1)));
		upload("hours.txt", "Open 9 to 5");
		upload("prices.txt", "Coffee is $3");
		hoursChunkId = jdbc.sql("SELECT max(id) FROM chunks WHERE content = 'Open 9 to 5'").query(Long.class).single();
	}

	@Test
	void answersWithACitationToTheClosestChunk() throws Exception {
		when(embeddingClient.embedQuery(anyString())).thenReturn(embedding(0));
		when(llmClient.generateJson(anyString(), anyString())).thenReturn(
				"{\"answerable\": true, \"answer\": \"9 to 5\", \"citedChunkIds\": [" + hoursChunkId + "]}");

		ask("When are you open?").andExpect(status().isOk())
			.andExpect(jsonPath("$.answer").value("9 to 5"))
			.andExpect(jsonPath("$.citations.length()").value(1))
			.andExpect(jsonPath("$.citations[0].filename").value("hours.txt"))
			.andExpect(jsonPath("$.citations[0].content").value("Open 9 to 5"));
	}

	@Test
	void saysUnknownWhenNoChunkIsClose() throws Exception {
		when(embeddingClient.embedQuery(anyString())).thenReturn(embedding(2));

		ask("Capital of France?").andExpect(status().isOk()).andExpect(jsonPath("$.answered").value(false));
	}

	@Test
	void rejectsABlankQuestion() throws Exception {
		ask(" ").andExpect(status().isBadRequest());
	}

	@Test
	void deletingADocumentDeletesItsChunks() throws Exception {
		long documentId = jdbc.sql("SELECT document_id FROM chunks WHERE id = ?")
			.params(hoursChunkId)
			.query(Long.class)
			.single();

		mvc.perform(delete("/api/documents/" + documentId)).andExpect(status().isNoContent());

		assertThat(jdbc.sql("SELECT count(*) FROM chunks WHERE id = ?").params(hoursChunkId).query(Long.class).single())
			.isZero();
		mvc.perform(delete("/api/documents/" + documentId)).andExpect(status().isNotFound());
	}

	private void upload(String filename, String text) throws Exception {
		mvc.perform(multipart("/api/documents").file(new MockMultipartFile("file", filename, "text/plain", text.getBytes())))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.chunkCount").value(1));
	}

	private ResultActions ask(String question) throws Exception {
		return mvc.perform(post("/api/ask").contentType(MediaType.APPLICATION_JSON)
			.content("{\"question\": \"" + question + "\"}"));
	}

	/** All zeros except one position, so different positions have a similarity of 0. */
	private static float[] embedding(int position) {
		float[] values = new float[768];
		values[position] = 1;
		return values;
	}

}
