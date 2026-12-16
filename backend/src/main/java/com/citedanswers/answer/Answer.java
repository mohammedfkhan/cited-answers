package com.citedanswers.answer;

import java.util.List;

import com.citedanswers.retrieval.RetrievedChunk;

/** What the API returns. When answered is false, there are no citations. */
public record Answer(boolean answered, String answer, List<RetrievedChunk> citations) {

	static Answer unknown() {
		return new Answer(false, "I don't know", List.of());
	}

}
