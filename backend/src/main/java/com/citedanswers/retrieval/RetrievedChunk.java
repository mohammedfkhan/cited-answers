package com.citedanswers.retrieval;

/** A chunk found by search. A higher similarity means its meaning is closer to the question. */
public record RetrievedChunk(long id, long documentId, String filename, int pageNumber, String content,
		double similarity) {
}
