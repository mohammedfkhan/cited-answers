package com.citedanswers.document;

/** A passage that has not been saved yet, so it has no id. */
public record NewChunk(int pageNumber, String content) {
}
