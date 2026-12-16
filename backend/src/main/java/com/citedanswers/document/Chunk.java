package com.citedanswers.document;

/** A stored passage of a document. */
public record Chunk(long id, int chunkIndex, int pageNumber, String content) {
}
