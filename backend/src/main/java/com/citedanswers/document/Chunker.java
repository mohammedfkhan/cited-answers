package com.citedanswers.document;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

/** Splits text into overlapping chunks without cutting words in half. */
@Component
public class Chunker {

	static final int MAX_CHARS = 1000;

	/** Repeated text between neighbours, so a sentence on a boundary is not lost. */
	static final int OVERLAP_CHARS = 200;

	public List<String> split(String rawText) {
		// Postgres cannot store the NUL character. Collapsing whitespace removes PDF line breaks.
		String text = rawText.replace("\u0000", "").replaceAll("\\s+", " ").strip();
		List<String> chunks = new ArrayList<>();
		int start = 0;
		while (start < text.length()) {
			int end = Math.min(start + MAX_CHARS, text.length());
			if (end == text.length()) {
				chunks.add(text.substring(start));
				break;
			}
			// Move the end back to the last space, so we do not cut a word.
			int lastSpace = text.lastIndexOf(' ', end);
			if (lastSpace > start + OVERLAP_CHARS) {
				end = lastSpace;
			}
			chunks.add(text.substring(start, end));

			// Step back to create the overlap, then forward to the start of a word.
			start = end - OVERLAP_CHARS;
			int nextSpace = text.indexOf(' ', start);
			if (nextSpace != -1 && nextSpace < end) {
				start = nextSpace + 1;
			}
		}
		return chunks;
	}

}
