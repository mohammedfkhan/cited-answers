package com.citedanswers.document;

/** One row in the list of uploaded documents. */
public record DocumentSummary(long id, String filename, int chunkCount) {
}
