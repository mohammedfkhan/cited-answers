package com.citedanswers.llm;

import java.util.List;

/**
 * Turns text into embeddings: lists of numbers that represent meaning. The rest of the
 * app depends on this interface, not on a specific provider.
 */
public interface EmbeddingClient {

	/** Returns one embedding per text, in the same order. */
	List<float[]> embedDocuments(List<String> texts);

	/** Embeds a question so it can be compared with document embeddings. */
	float[] embedQuery(String question);

}
