package com.citedanswers.retrieval;

/**
 * A chunk found by search. A higher similarity means its meaning is closer to the question.
 * documentStart is the first text of its document, which usually includes the title.
 */
public record RetrievedChunk(long id, long documentId, String filename, String documentStart, int pageNumber,
		String content, double similarity) {
}
