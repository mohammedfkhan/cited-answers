package com.citedanswers.answer;

import java.util.List;

import com.citedanswers.llm.LlmClient;
import com.citedanswers.retrieval.RetrievalService;
import com.citedanswers.retrieval.RetrievedChunk;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Uses a fake LLM, so we control exactly what it replies. */
class AnswerServiceTest {

	private final RetrievalService retrieval = mock(RetrievalService.class);

	private final LlmClient llm = mock(LlmClient.class);

	private final AnswerService service = new AnswerService(retrieval, llm, new JsonMapper());

	@Test
	void returnsOnlyTheCitedChunks() {
		searchFinds(chunk(1, 0.8), chunk(2, 0.7));
		llmReplies("{\"answerable\": true, \"answer\": \"Two hours\", \"citedChunkIds\": [2]}");

		Answer answer = service.answer("How long?");

		assertThat(answer.answer()).isEqualTo("Two hours");
		assertThat(answer.citations()).containsExactly(chunk(2, 0.7));
	}

	@Test
	void doesNotCallTheLlmWhenNothingIsRelevant() {
		searchFinds(chunk(1, 0.5));

		assertThat(service.answer("Capital of France?")).isEqualTo(Answer.unknown());
		verifyNoInteractions(llm);
	}

	@Test
	void saysUnknownWhenTheLlmFindsNoAnswer() {
		searchFinds(chunk(1, 0.8));
		llmReplies("{\"answerable\": false, \"answer\": \"\", \"citedChunkIds\": []}");

		assertThat(service.answer("Who?")).isEqualTo(Answer.unknown());
	}

	@Test
	void saysUnknownWhenTheOnlyCitationIsInvented() {
		searchFinds(chunk(1, 0.8));
		llmReplies("{\"answerable\": true, \"answer\": \"Made up\", \"citedChunkIds\": [999]}");

		assertThat(service.answer("Who?")).isEqualTo(Answer.unknown());
	}

	@Test
	void tellsTheLlmWhichDocumentEachPassageIsFrom() {
		searchFinds(chunk(1, 0.8));
		llmReplies("{\"answerable\": false, \"answer\": \"\", \"citedChunkIds\": []}");

		service.answer("Who?");

		verify(llm).generateJson(anyString(), contains("\"documentStart\":\"Course 101\""));
	}

	private void searchFinds(RetrievedChunk... chunks) {
		when(retrieval.search(anyString())).thenReturn(List.of(chunks));
	}

	private void llmReplies(String reply) {
		when(llm.generateJson(anyString(), anyString())).thenReturn(reply);
	}

	private static RetrievedChunk chunk(long id, double similarity) {
		return new RetrievedChunk(id, 1, "file.pdf", "Course 101", 1, "text " + id, similarity);
	}

}
